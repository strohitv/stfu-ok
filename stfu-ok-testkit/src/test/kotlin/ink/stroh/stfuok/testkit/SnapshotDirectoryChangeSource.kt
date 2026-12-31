package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import kotlin.io.path.isDirectory
import kotlin.streams.asSequence

/**
 * Test only: reports the differences between snapshots of the watched directories when [compare] is called; a
 * rename comes as deleted plus created. Not an adapter of the app (DEC Q113: polling stays in the core).
 */
class SnapshotDirectoryChangeSource : DirectoryChangeSource {

    private inner class Watch(val directory: Path, val recursive: Boolean, val listener: DirectoryListener) {
        var snapshot = snapshot(directory, recursive)
    }

    /** Size and modification time per path. */
    private data class State(val size: Long, val modified: Long)

    private val watches = mutableListOf<Watch>()

    override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration {
        val path = Path.of(directory)
        if (!path.isDirectory()) return WatchRegistration.Failed("not a directory: $directory")
        val watch = Watch(path, recursive, listener)
        watches += watch
        return WatchRegistration.Active { watches -= watch }
    }

    fun compare() {
        for (watch in watches.toList()) {
            if (!watch.directory.isDirectory()) {
                watches -= watch
                watch.listener.unavailable("${watch.directory} is gone")
                continue
            }
            val now = snapshot(watch.directory, watch.recursive)
            val before = watch.snapshot
            watch.snapshot = now
            (now.keys - before.keys).sorted().forEach { watch.listener.changed(FileChange.Created(it)) }
            (before.keys - now.keys).sorted().forEach { watch.listener.changed(FileChange.Deleted(it)) }
            now.filter { (path, state) -> before[path]?.let { it != state } == true }.keys.sorted()
                .forEach { watch.listener.changed(FileChange.Modified(it)) }
        }
    }

    private fun snapshot(directory: Path, recursive: Boolean): Map<String, State> {
        val paths = if (recursive) Files.walk(directory).use { it.asSequence().drop(1).toList() } else Files.list(directory).use { it.toList() }
        return paths.mapNotNull { path ->
            runCatching { Files.readAttributes(path, BasicFileAttributes::class.java) }.getOrNull()
                ?.let { path.toString() to State(it.size(), it.lastModifiedTime().toMillis()) }
        }.toMap()
    }
}
