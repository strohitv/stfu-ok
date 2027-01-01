package ink.stroh.stfuok.instance

import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * One running app per data folder (DEC Q229, X2): an exclusive lock on "instance.lock". The operating system frees it
 * when the process ends, also after a crash.
 */
class InstanceLock(private val folder: Path) {
    /** The lock, or null when another instance holds it. */
    fun tryAcquire(): Held? {
        Files.createDirectories(folder)
        val channel = FileChannel.open(folder.resolve(FILE), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
        val lock = try {
            channel.tryLock()
        } catch (_: OverlappingFileLockException) {
            null
        }
        if (lock == null) {
            channel.close()
            return null
        }
        return Held(channel, lock)
    }

    /** Held until closed or the process ends. */
    class Held(private val channel: FileChannel, private val lock: FileLock) : AutoCloseable {
        override fun close() {
            lock.release()
            channel.close()
        }
    }

    private companion object {
        const val FILE = "instance.lock"
    }
}
