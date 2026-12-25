package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import javafx.scene.control.Button
import javafx.scene.control.Labeled
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS7a items 33, 34, 3: the component on JavaFX's headless platform. */
class PlaylistServiceWindowTest {
    private val fake = FakePlaylistServiceClient(version = "1.2.3")
    private val direct = Executor { it.run() }
    private val ticker = ManualTicker()

    private fun context(locale: Locale = Locale.GERMAN) = WindowContext(
        client = fake,
        address = "pi.local",
        locale = locale,
        worker = direct,
        fx = direct,
        waiter = direct,
        zone = ZoneId.of("Europe/Berlin"),
        browser = { true },
        ticker = ticker,
        onAccessKeyRenewed = {},
    )

    @Test
    fun theComponentShowsTheStatusLineAndTheThreeTabsWithTextsFromTheBundle() {
        val shown = FxThread.run {
            val window = PlaylistServiceWindow(context())
            window.open()
            val buttons = window.lookupAll(".button").filterIsInstance<Button>()
            listOf(
                window.tabs.tabs.map { it.text },
                window.statusAddress.text,
                window.statusVersion.text,
                window.statusState.text,
                buttons.none { it.text.isNullOrBlank() || it.text.startsWith("%") },
            )
        }

        assertEquals(listOf(listOf("Kanäle", "Aufgaben", "Einstellungen"), "pi.local", "Version 1.2.3", "Verbunden", true), shown)
    }
}
