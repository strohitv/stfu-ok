package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7a items 11-15, P7 (DEC Q279): the tab "Kanäle". */
class ChannelsModelTest {
    private val fake = FakePlaylistServiceClient()
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val waiter = QueueExecutor()
    private val texts = WindowTexts(Locale.GERMAN)
    private val connection = ConnectionModel(fake, "pi.local", texts, worker, fx)
    private val opened = mutableListOf<String>()
    private var browserWorks = true
    private val model = ChannelsModel(fake, texts, worker, fx, connection, browser = { opened += it; browserWorks }, waiter = waiter)

    private fun linkInService(id: String, title: String) {
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel(id, title, "1//r"))
        fake.link(LinkJson("c", "v", "http://127.0.0.1:1"))
    }

    @Test
    fun theListShowsTitleChannelIdAndWhetherASignInIsNeeded() {
        linkInService("UC-1", "Kanal")
        linkInService("UC-2", "Zweiter")

        model.load()
        settle(worker, fx)

        assertEquals(listOf("Kanal (UC-1)", "Zweiter (UC-2)"), model.rows.map { it.text })
        assertEquals("Kanal (UC-1) (Anmeldung erforderlich)", ChannelRow.of(ChannelJson(1, "Kanal", "UC-1", needsSignIn = true), texts).text)
    }
}
