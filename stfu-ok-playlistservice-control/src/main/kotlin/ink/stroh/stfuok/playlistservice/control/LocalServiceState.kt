package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * PS7c item 11: the state of the service on this computer. Its answer to GET /version says it runs; without one, the
 * lock it holds while it runs (PS5 P8, playlistservice.lock) tells "läuft, aber nicht erreichbar" from "läuft nicht".
 */
sealed interface LocalServiceState {
    fun text(texts: ControlTexts): String

    data class Running(val version: String) : LocalServiceState {
        override fun text(texts: ControlTexts) = texts.text("state.running", version)
    }

    data object Unreachable : LocalServiceState {
        override fun text(texts: ControlTexts) = texts.text("state.unreachable")
    }

    /** Another service that does not answer; nothing on this computer tells more (DEC Q314 c). */
    data object NotReachable : LocalServiceState {
        override fun text(texts: ControlTexts) = texts.text("state.notReachable")
    }

    data object Stopped : LocalServiceState {
        override fun text(texts: ControlTexts) = texts.text("state.stopped")
    }

    data object NotSetUp : LocalServiceState {
        override fun text(texts: ControlTexts) = texts.text("local.missing")
    }

    data class Unreadable(val reason: String) : LocalServiceState {
        override fun text(texts: ControlTexts) = texts.text("local.unreadable", reason)
    }

    companion object {
        const val LOCK_FILE = "playlistservice.lock"

        fun of(folder: Path, clients: (PlaylistServiceConnection) -> PlaylistServiceClient): LocalServiceState =
            when (val reading = LocalService.read(folder)) {
                LocalService.Reading.Missing -> NotSetUp
                is LocalService.Reading.Unreadable -> Unreadable(reading.reason)
                is LocalService.Reading.Found -> when (val answer = clients(reading.connection).version()) {
                    is ClientResult.Success -> Running(answer.value.version)
                    is ClientResult.Failure -> if (lockHeld(folder)) Unreachable else Stopped
                }
            }

        /**
         * Whether a service holds the lock: a free lock is taken and given back at once. A service starting in that
         * moment would refuse its start; the window is a few microseconds.
         */
        fun lockHeld(folder: Path): Boolean {
            val file = folder.resolve(LOCK_FILE)
            if (!Files.exists(file)) return false
            return try {
                FileChannel.open(file, StandardOpenOption.WRITE).use { channel ->
                    val lock = channel.tryLock() ?: return true
                    lock.release()
                    false
                }
            } catch (_: OverlappingFileLockException) {
                true
            } catch (_: IOException) {
                false
            }
        }
    }
}
