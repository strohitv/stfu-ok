package ink.stroh.stfuok.adapter.filesystem.watch

import com.sun.nio.file.ExtendedWatchEventModifier
import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.ClosedWatchServiceException
import java.nio.file.FileSystems
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardWatchEventKinds.ENTRY_CREATE
import java.nio.file.StandardWatchEventKinds.ENTRY_DELETE
import java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY
import java.nio.file.StandardWatchEventKinds.OVERFLOW
import java.nio.file.WatchEvent
import java.nio.file.WatchKey
import java.nio.file.WatchService
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.Executor
import java.util.concurrent.ThreadFactory

/**
 * Native directory monitoring through the JDK's WatchService (DEC F2), verified in the JDK 25 source: inotify on
 * Linux, one watch per directory, so every subdirectory is registered and a new one is listed after registering it;
 * ReadDirectoryChangesW on Windows, recursive through FILE_TREE ([fileTree]). The JDK reports no rename of the
 * watched directory itself, so its parent is watched too (DEC F3). One watch service and one daemon thread serve all
 * watches; the listener is called only through [executor] and never after cancel (DEC F6).
 */
class WatchServiceDirectoryChangeSource internal constructor(
    private val executor: Executor,
    private val fileTree: Boolean,
    /** The JDK class that is native here; any other (the polling one) gives Failed (DEC F4). */
    private val expectedService: String,
    private val newService: () -> WatchService,
    private val register: (directory: Path, service: WatchService, tree: Boolean) -> WatchKey,
    private val threads: ThreadFactory,
) : DirectoryChangeSource, AutoCloseable {

    constructor(executor: Executor, fileTree: Boolean, expectedService: String) : this(
        executor, fileTree, expectedService, { FileSystems.getDefault().newWatchService() }, ::registerDirectory,
        ThreadFactory { task -> Thread(task, "stfu-ok-watch").apply { isDaemon = true } },
    )

    private enum class Role { TREE, PARENT }

    private class Watch(val root: Path, val recursive: Boolean, val listener: DirectoryListener) {
        /** Set on the caller's thread by cancel; checked on the executor before every listener call. */
        @Volatile
        var cancelled = false

        /** No more signals are handed to the executor (cancelled or unavailable). */
        var ended = false
    }

    /** One use of a registered directory: a watch's tree, or the parent that shows the watched directory going away. */
    private class Use(val watch: Watch, val role: Role, val directory: Path)

    private class Registered(var tree: Boolean) {
        val uses = mutableListOf<Use>()
    }

    private val lock = Any()
    private val keys = mutableMapOf<WatchKey, Registered>()
    private var service: WatchService? = null
    private var unsupported: String? = null
    private var closed = false

    override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration = synchronized(lock) {
        if (closed) return WatchRegistration.Failed("directory monitoring has been shut down")
        val root = Path.of(directory)
        if (!Files.isDirectory(root)) return WatchRegistration.Failed("not a directory: $directory")
        val service = service() ?: return WatchRegistration.Failed(unsupported!!)
        val watch = Watch(root, recursive, listener)
        try {
            if (fileTree) attach(service, watch, root, Role.TREE, tree = recursive)
            else directoriesIn(root, recursive).forEach { attach(service, watch, it, Role.TREE, tree = false, skipDenied = it != root) }
        } catch (e: Exception) {
            release(watch)
            return WatchRegistration.Failed("cannot watch $directory: ${reason(e)}")
        }
        root.toAbsolutePath().parent?.let { parent ->
            try {
                attach(service, watch, parent, Role.PARENT, tree = false)
            } catch (e: Exception) {
                LOG.log(System.Logger.Level.INFO, "Cannot watch the parent of {0}, a rename is found by the safety rescan: {1}", directory, reason(e))
            }
        }
        WatchRegistration.Active { cancel(watch) }
    }

    override fun close() {
        val service = synchronized(lock) {
            closed = true
            keys.values.flatMap { it.uses }.forEach { it.watch.cancelled = true; it.watch.ended = true }
            keys.keys.forEach { it.cancel() }
            keys.clear()
            service
        }
        service?.close()
    }

    private fun cancel(watch: Watch) = synchronized(lock) {
        watch.cancelled = true
        watch.ended = true
        release(watch)
    }

    /** The watch service, created with its thread at the first watch; null when it is not the native one here. */
    private fun service(): WatchService? {
        service?.let { return it }
        if (unsupported != null) return null
        val created = try {
            newService()
        } catch (e: Exception) {
            unsupported = "no watch service: ${reason(e)}"
            return null
        }
        if (created.javaClass.name != expectedService) {
            created.close()
            unsupported = "the JDK watches by ${created.javaClass.name} here, not natively"
            return null
        }
        service = created
        threads.newThread { take(created) }.start()
        return created
    }

    private fun attach(service: WatchService, watch: Watch, directory: Path, role: Role, tree: Boolean, skipDenied: Boolean = false) {
        val alreadyTree = keys.values.any { registered -> registered.tree && registered.uses.any { it.directory == directory } }
        val key = try {
            register(directory, service, tree || alreadyTree)
        } catch (e: AccessDeniedException) {
            if (skipDenied) return
            throw e
        }
        keys.getOrPut(key) { Registered(tree || alreadyTree) }.apply {
            this.tree = this.tree || tree
            // Listed and reported by its event, a new subdirectory comes here twice; each change must come once.
            if (uses.none { it.watch === watch && it.role == role && it.directory == directory }) uses += Use(watch, role, directory)
        }
    }

    private fun release(watch: Watch) = detach { it.watch === watch }

    /** Removes the uses that match; a directory nobody uses any more is no longer watched. */
    private fun detach(matches: (Use) -> Boolean) {
        val emptied = keys.filterValues { registered -> registered.uses.removeIf(matches) && registered.uses.isEmpty() }.keys
        emptied.forEach { it.cancel(); keys.remove(it) }
    }

    private fun take(service: WatchService) {
        while (true) {
            val key = try {
                service.take()
            } catch (_: ClosedWatchServiceException) {
                return
            } catch (_: InterruptedException) {
                return
            }
            val events = key.pollEvents()
            synchronized(lock) {
                val registered = keys[key] ?: return@synchronized
                events.forEach { handle(service, registered, it) }
                if (!key.reset()) invalidated(key, registered)
            }
        }
    }

    private fun handle(service: WatchService, registered: Registered, event: WatchEvent<*>) {
        for (use in registered.uses.toList()) {
            val watch = use.watch
            if (watch.ended) continue
            if (event.kind() == OVERFLOW) {
                overflowed(service, use)
                continue
            }
            val name = event.context() as Path
            val path = use.directory.resolve(name)
            when (use.role) {
                Role.PARENT -> if (event.kind() == ENTRY_DELETE && path == watch.root) unavailable(watch, "${watch.root} was renamed or deleted")
                Role.TREE -> if (watch.recursive || name.nameCount == 1) changed(service, watch, event, path)
            }
        }
    }

    private fun changed(service: WatchService, watch: Watch, event: WatchEvent<*>, path: Path) {
        val change = when (event.kind()) {
            ENTRY_CREATE -> FileChange.Created(path.toString())
            ENTRY_MODIFY -> FileChange.Modified(path.toString())
            else -> FileChange.Deleted(path.toString())
        }
        deliver(watch) { changed(change) }
        if (fileTree || !watch.recursive) return
        when (event.kind()) {
            ENTRY_CREATE -> if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) added(service, watch, path)
            // A subdirectory moved away keeps its inotify watch under the old name; it is no longer below the root.
            ENTRY_DELETE -> detach { it.watch === watch && it.role == Role.TREE && it.directory != watch.root && it.directory.startsWith(path) }
        }
    }

    /** Linux: registers a new subdirectory, then reports what was written into it before (DEC F2, F5). */
    private fun added(service: WatchService, watch: Watch, directory: Path) {
        try {
            addTree(service, watch, directory)
        } catch (e: Exception) {
            LOG.log(System.Logger.Level.WARNING, "Cannot watch the new directory {0}: {1}", directory, reason(e))
            unavailable(watch, "cannot watch the new directory $directory: ${reason(e)}")
        }
    }

    /**
     * Registers [directory] before listing it: what appears later gives an event, what was there before is listed,
     * and a listed subdirectory is registered the same way. Listing first would miss one created in between.
     */
    private fun addTree(service: WatchService, watch: Watch, directory: Path) {
        attach(service, watch, directory, Role.TREE, tree = false, skipDenied = true)
        for (child in children(directory)) {
            deliver(watch) { changed(FileChange.Created(child.toString())) }
            if (Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) addTree(service, watch, child)
        }
    }

    private fun overflowed(service: WatchService, use: Use) {
        val watch = use.watch
        when (use.role) {
            Role.PARENT -> if (!Files.isDirectory(watch.root)) unavailable(watch, "${watch.root} is gone")
            Role.TREE -> {
                deliver(watch) { overflow() }
                if (!fileTree && watch.recursive) resync(service, watch)
            }
        }
    }

    /** Linux: subdirectories created during an overflow may be unwatched; the core rescans their files. */
    private fun resync(service: WatchService, watch: Watch) {
        val watched = keys.values.flatMap { it.uses }.filter { it.watch === watch && it.role == Role.TREE }.map { it.directory }.toSet()
        try {
            directoriesIn(watch.root, recursive = true).filter { it !in watched }.forEach { attach(service, watch, it, Role.TREE, tree = false, skipDenied = true) }
        } catch (e: Exception) {
            LOG.log(System.Logger.Level.WARNING, "Cannot watch below {0} after lost events: {1}", watch.root, reason(e))
            unavailable(watch, "cannot watch below ${watch.root}: ${reason(e)}")
        }
    }

    /** The directory of [key] is gone or no longer watchable. */
    private fun invalidated(key: WatchKey, registered: Registered) {
        keys.remove(key)
        for (use in registered.uses) {
            val watch = use.watch
            val gone = when (use.role) {
                Role.TREE -> use.directory == watch.root
                Role.PARENT -> !Files.isDirectory(watch.root)
            }
            if (gone) unavailable(watch, "${watch.root} is gone")
        }
    }

    private fun unavailable(watch: Watch, reason: String) {
        if (watch.ended) return
        watch.ended = true
        release(watch)
        deliver(watch) { unavailable(reason) }
    }

    private fun deliver(watch: Watch, signal: DirectoryListener.() -> Unit) {
        executor.execute { if (!watch.cancelled) watch.listener.signal() }
    }

    private companion object {
        val LOG: System.Logger = System.getLogger(WatchServiceDirectoryChangeSource::class.java.name)
        val KINDS = arrayOf<WatchEvent.Kind<*>>(ENTRY_CREATE, ENTRY_DELETE, ENTRY_MODIFY)

        fun registerDirectory(directory: Path, service: WatchService, tree: Boolean): WatchKey =
            if (tree) directory.register(service, KINDS, ExtendedWatchEventModifier.FILE_TREE) else directory.register(service, *KINDS)

        /** [root] and, when [recursive], every directory below it that can be read; links are not followed. */
        fun directoriesIn(root: Path, recursive: Boolean): List<Path> {
            if (!recursive) return listOf(root)
            val found = mutableListOf<Path>()
            Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes) = FileVisitResult.CONTINUE.also { found.add(dir) }
                override fun visitFileFailed(file: Path, exc: IOException) = FileVisitResult.CONTINUE
            })
            return found
        }

        fun children(directory: Path): List<Path> = try {
            Files.newDirectoryStream(directory).use { it.toList() }
        } catch (_: IOException) {
            emptyList()
        }

        fun reason(e: Exception) = "${e.javaClass.simpleName}: ${e.message}"
    }
}
