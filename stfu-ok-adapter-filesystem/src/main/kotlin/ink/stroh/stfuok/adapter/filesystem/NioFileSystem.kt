package ink.stroh.stfuok.adapter.filesystem

import ink.stroh.stfuok.core.domain.FileEntry
import ink.stroh.stfuok.core.port.outbound.DirectoryListing
import ink.stroh.stfuok.core.port.outbound.FileOperation
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributes

/** The file system port on java.nio (spec/07, DEC Q46, Q113): what the core scans, polls and moves. */
class NioFileSystem : FileSystemPort {
    /** Null also when the entry cannot be read (for example no permission): there is nothing the core can use. */
    override fun stat(path: String): FileEntry? = entry(Path.of(path))

    /** A child that vanishes or cannot be read meanwhile (for example a broken link) is left out. */
    override fun list(directory: String): DirectoryListing = try {
        Files.newDirectoryStream(Path.of(directory)).use { children -> DirectoryListing.Listed(children.mapNotNull(::entry)) }
    } catch (e: IOException) {
        DirectoryListing.Unreadable(reason(e))
    }

    /**
     * Opens the file for writing and tries a lock, released at once (spec/07 readiness check). Windows refuses the
     * open while a program writes without sharing (as the old app relied on); Linux and macOS only see programs
     * that lock the file, so there the stability period does the work.
     */
    override fun canOpenForWriting(path: String): Boolean = try {
        FileChannel.open(Path.of(path), StandardOpenOption.WRITE).use { channel -> channel.tryLock()?.let { it.release(); true } ?: false }
    } catch (_: IOException) {
        false
    } catch (_: OverlappingFileLockException) {
        false
    }

    /** DEC Q46: never replaces an existing target; across volumes java.nio copies and deletes. */
    override fun move(source: String, target: String): FileOperation = operation { Files.move(Path.of(source), Path.of(target)) }

    override fun createDirectory(path: String): FileOperation = operation { Files.createDirectories(Path.of(path)) }

    private fun operation(change: () -> Unit): FileOperation = try {
        change()
        FileOperation.Done
    } catch (e: IOException) {
        FileOperation.Failed(reason(e))
    }

    /** The exception's kind and message, for the log (an AccessDeniedException carries only the path). */
    private fun reason(e: IOException) = "${e.javaClass.simpleName}: ${e.message}"

    private fun entry(path: Path): FileEntry? = try {
        val attributes = Files.readAttributes(path, BasicFileAttributes::class.java)
        FileEntry(
            path = path.toString(),
            name = path.fileName?.toString() ?: path.toString(),
            isDirectory = attributes.isDirectory,
            hidden = Files.isHidden(path),
            size = attributes.size(),
            created = attributes.creationTime().toInstant(),
            lastModified = attributes.lastModifiedTime().toInstant(),
        )
    } catch (_: IOException) {
        null
    }
}
