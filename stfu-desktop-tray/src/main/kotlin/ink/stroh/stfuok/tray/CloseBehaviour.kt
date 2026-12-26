package ink.stroh.stfuok.tray

import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC X8, Q271 (a): what closing a program's window does. With a tray icon that can be seen the program goes on in the tray
 * and says so once (marker file in [folder]); without one ([trayVisible] false, also when the setting "Kein
 * Tray-Symbol sichtbar" is on) it [ask]s between the background and quitting. Starting the program again shows it.
 */
class CloseBehaviour(
    private val folder: Path,
    /** The hint shown the first time the window goes to the tray, and the question without a visible tray; in the language now. */
    private val hint: () -> String,
    private val question: () -> String,
    private val trayVisible: () -> Boolean,
    private val tell: (String) -> Unit,
    private val ask: (String) -> Choice,
) {
    /** STAY: the question was cancelled (Esc), the window stays open. */
    enum class Choice { BACKGROUND, QUIT, STAY }

    fun closeRequested(): Choice {
        if (!trayVisible()) return ask(question())
        val marker = folder.resolve(HINT_MARKER)
        if (!Files.exists(marker)) {
            tell(hint())
            Files.createDirectories(folder)
            Files.writeString(marker, "")
        }
        return Choice.BACKGROUND
    }

    private companion object {
        const val HINT_MARKER = "background-hint-shown"
    }
}
