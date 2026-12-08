package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.FileEntry
import ink.stroh.stfuok.core.port.outbound.DirectoryListing
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import java.time.Instant

/** In-memory fake of [FileSystemPort] with "/" as separator. */
class InMemoryFileSystem : FileSystemPort {
    private val entries = linkedMapOf<String, FileEntry>()
    private val unreadable = mutableSetOf<String>()
    private val locked = mutableSetOf<String>()

    fun directory(path: String, hidden: Boolean = false): FileEntry =
        put(FileEntry(path, path.substringAfterLast('/'), isDirectory = true, hidden, 0, Instant.EPOCH, Instant.EPOCH))

    fun file(
        path: String,
        size: Long = 100,
        created: Instant = Instant.EPOCH,
        lastModified: Instant = Instant.EPOCH,
        hidden: Boolean = false,
    ): FileEntry = put(FileEntry(path, path.substringAfterLast('/'), isDirectory = false, hidden, size, created, lastModified))

    /** Makes [path] a directory that cannot be listed. */
    fun unreadable(path: String) {
        directory(path)
        unreadable += path
    }

    /** Removes the entry at [path], as if it was deleted. */
    fun delete(path: String) {
        entries -= path
    }

    /** Makes [path] a file that another program still holds open, or releases it. */
    fun locked(path: String, isLocked: Boolean = true) {
        if (isLocked) locked += path else locked -= path
    }

    private fun put(entry: FileEntry): FileEntry {
        entries[entry.path] = entry
        return entry
    }

    override fun stat(path: String): FileEntry? = entries[path]

    override fun list(directory: String): DirectoryListing =
        if (directory in unreadable) DirectoryListing.Unreadable("no permission (fake)") else DirectoryListing.Listed(entries.values.filter { it.path.substringBeforeLast('/') == directory })

    override fun canOpenForWriting(path: String): Boolean = path in entries && path !in locked
}
