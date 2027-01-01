package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import org.junit.jupiter.api.io.TempDir
import org.springframework.context.ConfigurableApplicationContext
import java.net.ServerSocket
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** CS7a3 test 4 (P1-P4): the mock service starts with the test channel, and a task "Sofort" ends done. */
class PlaylistServiceMockIT {
    @TempDir
    lateinit var folder: Path
    private var context: ConfigurableApplicationContext? = null

    @AfterTest
    fun stop() {
        context?.close()
    }

    private fun <T> value(result: UseCaseResult<T>): T = assertIs<UseCaseResult.Success<T>>(result, "$result").value

    @Test
    fun theMockStartsWithTheTestChannelAndATaskSofortEndsDone() {
        val port = ServerSocket(0).use { it.localPort }
        val started = PlaylistServiceMock.application().run(
            "--stfuok.playlistservice.folder=$folder",
            "--stfuok.playlistservice.server.port=$port",
            "--STFUOK_GOOGLE_CLIENT_ID=stfu-ok-mock-client",
            "--STFUOK_GOOGLE_CLIENT_SECRET=stfu-ok-mock-secret",
        ).also { context = it }
        val channels = started.getBean(ChannelPort::class.java)
        val tasks = started.getBean(TaskPort::class.java)

        val linked: List<Channel> = value(channels.channels())
        val playlists: List<PlaylistInfo> = value(channels.playlists(linked.single().id))
        value(tasks.create(TaskInput(linked.single().id, "abcdefghijk", "PL-stfu-ok-mock-1")))
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        fun states() = value(tasks.list(TaskFilter())).map { it.state }
        while (states() != listOf(TaskState.DONE) && System.nanoTime() < deadline) Thread.onSpinWait()

        assertIs<MockYouTube>(started.getBean(YouTubePort::class.java))
        assertEquals(listOf("stfu-ok Testkanal (Mock)"), linked.map { it.title })
        assertEquals(listOf("Testplaylist 1", "Testplaylist 2", "Testplaylist 3"), playlists.map { it.title })
        assertEquals(listOf(TaskState.DONE), states())
    }
}
