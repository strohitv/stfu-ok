package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC X8, Q271 (a): closing the window keeps the program in the tray, or asks where no tray icon can be seen. */
class CloseBehaviourTest {
    @TempDir
    lateinit var folder: Path

    private val told = mutableListOf<String>()
    private val asked = mutableListOf<String>()
    private var answer = CloseBehaviour.Choice.QUIT

    private fun behaviour(trayVisible: Boolean) = CloseBehaviour(ControlTexts(Locale.GERMAN), folder, { trayVisible }, { told += it }) { asked += it; answer }

    @Test
    fun withAVisibleTrayClosingHidesAndSaysSoOnlyTheFirstTime() {
        val choices = listOf(behaviour(true).closeRequested(), behaviour(true).closeRequested())

        assertEquals(listOf(CloseBehaviour.Choice.BACKGROUND, CloseBehaviour.Choice.BACKGROUND), choices)
        assertEquals(listOf("STFU-OK Playlistservice läuft im Tray weiter. Zum Beenden: Tray-Symbol > Beenden."), told)
        assertEquals(emptyList(), asked)
    }

    @Test
    fun withoutAVisibleTrayClosingAsksBetweenBackgroundAndQuit() {
        val quit = behaviour(false).closeRequested()
        answer = CloseBehaviour.Choice.BACKGROUND
        val background = behaviour(false).closeRequested()

        assertEquals(listOf(CloseBehaviour.Choice.QUIT, CloseBehaviour.Choice.BACKGROUND), listOf(quit, background))
        assertEquals(2, asked.size)
        assertEquals("Kein Tray-Symbol zu sehen. Soll STFU-OK Playlistservice im Hintergrund weiterlaufen? (Wieder öffnen: das Programm noch einmal starten.)", asked.first())
    }
}
