package ink.stroh.stfuok.playlistservice.control

import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC X8, Q271 (a): what closing the window does. With a tray icon that can be seen the program goes on in the tray
 * and says so once (marker file in [folder]); without one ([trayVisible] false, also when the setting "Kein
 * Tray-Symbol sichtbar" is on) it [ask]s between the background and quitting. Starting the program again shows it.
 */
class CloseBehaviour(
    private val texts: ControlTexts,
    private val folder: Path,
    private val trayVisible: () -> Boolean,
    private val tell: (String) -> Unit,
    private val ask: (String) -> Choice,
) {
    enum class Choice { BACKGROUND, QUIT }

    fun closeRequested(): Choice {
        if (!trayVisible()) return ask(texts.text("close.question"))
        val marker = folder.resolve(HINT_MARKER)
        if (!Files.exists(marker)) {
            tell(texts.text("close.hint"))
            Files.createDirectories(folder)
            Files.writeString(marker, "")
        }
        return Choice.BACKGROUND
    }

    private companion object {
        const val HINT_MARKER = "background-hint-shown"
    }
}
