package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.keys.Questions
import ink.stroh.stfuok.tray.CloseBehaviour
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType

/**
 * What closing the window shows (DEC X8, Q271, AC2c P4), as JavaFX dialogs so screen readers read them: the one-time
 * hint, and the question when no tray icon can be seen ("Im Hintergrund" on Enter and Esc). JavaFX thread only.
 */
class ControlCloseDialogs(private val texts: ControlTexts) {
    fun hint(text: String): Alert = Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).apply {
        title = texts.text("window.title")
        headerText = null
    }

    fun question(text: String): Questions.Choice<CloseBehaviour.Choice> = Questions.choice(
        Alert.AlertType.CONFIRMATION, texts.text("window.title"), text,
        listOf(texts.text("close.background") to CloseBehaviour.Choice.BACKGROUND, texts.text("close.quit") to CloseBehaviour.Choice.QUIT),
        default = CloseBehaviour.Choice.BACKGROUND, escape = CloseBehaviour.Choice.BACKGROUND,
    )

    fun tell(text: String) {
        hint(text).showAndWait()
    }

    fun ask(text: String): CloseBehaviour.Choice = question(text).ask()
}
