package ink.stroh.stfuok.playlistservice.app.start

import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * PS5 P8, DEC Q274: a lock on playlistservice.lock in the instance folder, held while the service runs. The OS
 * releases it when the process ends, also after a crash; the file itself stays.
 */
class InstanceLock private constructor(private val channel: FileChannel, private val lock: FileLock) : AutoCloseable {
    override fun close() {
        lock.release()
        channel.close()
    }

    companion object {
        const val FILE_NAME = "playlistservice.lock"

        /** The lock of [folder], or null when another service holds it. */
        fun claim(folder: Path): InstanceLock? {
            Files.createDirectories(folder)
            val channel = FileChannel.open(folder.resolve(FILE_NAME), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
            val lock = try {
                channel.tryLock()
            } catch (_: OverlappingFileLockException) {
                null // held by this process already
            }
            if (lock == null) {
                channel.close()
                return null
            }
            return InstanceLock(channel, lock)
        }
    }
}
