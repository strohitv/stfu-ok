package ink.stroh.stfuok.playlistservice.control

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC X8: the tray icon's menu; start, stop and the log folder only for the service on this computer. */
class TrayMenuTest {
    private val called = mutableListOf<String>()
    private val menu = TrayMenu(
        TrayMenu.Actions(open = { called += "open" }, start = { called += "start" }, stop = { called += "stop" }, logs = { called += "logs" }, quit = { called += "quit" }),
    )

    @Test
    fun theMenuOffersItsEntriesAndCallsThem() {
        val local = menu.entries(ControlTexts(Locale.GERMAN), localActions = true)
        val other = menu.entries(ControlTexts(Locale.ENGLISH), localActions = false)
        local.forEach { it.action() }

        assertEquals(listOf("Fenster öffnen", "Starten", "Stoppen", "Logverzeichnis öffnen", "Beenden"), local.map { it.label })
        assertEquals(listOf(true, true, true, true, true), local.map { it.enabled })
        assertEquals(listOf("Open the window", "Start", "Stop", "Open the log folder", "Quit"), other.map { it.label })
        assertEquals(listOf(true, false, false, false, true), other.map { it.enabled })
        assertEquals(listOf("open", "start", "stop", "logs", "quit"), called)
    }
}
