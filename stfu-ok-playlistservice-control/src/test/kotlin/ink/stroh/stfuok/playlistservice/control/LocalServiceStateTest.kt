package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import org.junit.jupiter.api.io.TempDir
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7c item 11: the service on this computer runs, does not run, or runs but does not answer. */
class LocalServiceStateTest {
    @TempDir
    lateinit var folder: Path

    private val service = FakePlaylistServiceClient(version = "1.2.3")
    private val texts = ControlTexts(Locale.GERMAN)

    private fun state() = LocalServiceState.of(folder) { service }

    @Test
    fun theStateComesFromTheAnswerAndTheServicesLock() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)
        val running = state()
        service.failAll(ClientError.Unreachable("refused"))
        val stopped = state()
        FileChannel.open(folder.resolve("playlistservice.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE).use { channel ->
            channel.lock().use {
                val unreachable = state()

                assertEquals(
                    listOf("läuft (Version 1.2.3)", "läuft nicht", "läuft, aber nicht erreichbar"),
                    listOf(running, stopped, unreachable).map { it.text(texts) },
                )
            }
        }
    }
}
