package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7a item 31, P6: client calls on the worker only, view models changed on the JavaFX executor only. */
class ThreadingTest {
    private val fake = FakePlaylistServiceClient()
    private var calls = 0
    private val client = object : PlaylistServiceClient by fake {
        override fun channels(): ClientResult<List<ChannelJson>> = fake.channels().also { calls++ }
    }
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val texts = WindowTexts(Locale.GERMAN)
    private val connection = ConnectionModel(client, "pi.local", texts, worker, fx)

    @Test
    fun aCallWaitsForTheWorkerAndItsAnswerForTheJavaFxExecutor() {
        val channels = ChannelsModel(client, texts, worker, fx, connection, browser = { true }, waiter = QueueExecutor())
        val tasks = TasksModel(client, texts, worker, fx, connection, ZoneId.of("UTC"), ManualTicker())
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//r"))
        fake.link(LinkJson("c", "v", "http://127.0.0.1:1"))

        channels.load()
        tasks.load()
        connection.connect()
        assertEquals(0, calls)
        assertEquals(3, worker.pending)

        worker.runAll()
        assertEquals(1, calls)
        assertEquals(0, channels.rows.size)
        assertEquals("Verbinde ...", connection.state.get())

        fx.runAll()
        assertEquals(1, channels.rows.size)
        assertEquals("Verbunden", connection.state.get())
    }
}
