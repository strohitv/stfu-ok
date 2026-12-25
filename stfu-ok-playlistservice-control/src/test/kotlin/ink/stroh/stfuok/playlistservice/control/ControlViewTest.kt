package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.playlistservice.window.PlaylistServiceWindow
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The program's view (DEC Q302): the state line with its actions and the PS7a window of the chosen service. */
class ControlViewTest {
    @TempDir
    lateinit var folder: Path

    private val direct = Executor { it.run() }
    private val service = FakePlaylistServiceClient(version = "1.2.3")
    private val ticker = ManualTicker()
    private val warned = mutableListOf<String>()

    private var target: ServiceTarget? = null

    private fun view(locale: Locale = Locale.GERMAN): ControlView {
        val target = { this.target ?: ServiceTarget.Local(folder) }
        val texts = ControlTexts(locale)
        val model = ControlModel(texts, direct, direct, ticker, target, clients = { service }) { ServiceTarget.state(it) { service } }
        return ControlView(
            ControlView.Context(texts, model, target, { service }, direct, direct, direct, ZoneId.of("Europe/Berlin"), { true }, ticker),
        ).apply { keyNotStored = { key, _ -> warned += key } }
    }

    @Test
    fun theLocalServicesWindowIsShownWhenItRunsAndARenewedKeyNeedsNoStoring() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)

        val shown = FxThread.run {
            val view = view()
            view.open()
            val window = assertIs<PlaylistServiceWindow>(view.content.center)
            window.ask = { true }
            window.tell = {}
            window.renewKey.fire()
            listOf(view.state.text, window.statusState.text)
        }

        assertEquals(listOf("läuft (Version 1.2.3)", "Verbunden"), shown)
        assertEquals(emptyList(), warned)
    }

    @Test
    fun aLanguageChangeSwitchesTheProgramsTextsAndTheWindow() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)

        val shown = FxThread.run {
            val view = view()
            view.open()
            view.switchLanguage(Locale.ENGLISH)
            val window = assertIs<PlaylistServiceWindow>(view.content.center)
            listOf(view.start.text, view.state.text, window.statusState.text)
        }

        assertEquals(listOf("Start", "running (version 1.2.3)", "Connected"), shown)
    }

    @Test
    fun savedSettingsReconnectTheWindowWithTheNewService() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)

        val shown = FxThread.run {
            val view = view()
            view.open()
            target = ServiceTarget.Local(folder.resolve("none"))
            view.reconnect()
            listOf(view.locale.language, (view.content.center as javafx.scene.control.Label).text.startsWith("no playlist service"))
        }

        assertEquals(listOf<Any>("de", true), shown)
    }
}
