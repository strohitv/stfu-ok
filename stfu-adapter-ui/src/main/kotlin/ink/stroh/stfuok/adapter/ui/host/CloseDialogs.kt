package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.keys.Questions
import ink.stroh.stfuok.tray.CloseBehaviour
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType

/**
 * What closing the main window shows (KB4 P4, AC2c P4), as JavaFX dialogs so screen readers read them: the one-time
 * hint, and the question when no tray icon can be seen ("Im Hintergrund weiterlaufen" on Enter, "Abbrechen" on Esc).
 * JavaFX thread only.
 */
class CloseDialogs(private val messages: UiMessages) {
    fun hint(text: String): Alert = Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).apply {
        title = messages.text("main.background.title")
        headerText = null
    }

    fun question(text: String): Questions.Choice<CloseBehaviour.Choice> = Questions.choice(
        Alert.AlertType.CONFIRMATION, messages.text("main.title"), text,
        listOf(
            messages.text("main.close.background") to CloseBehaviour.Choice.BACKGROUND,
            messages.text("menu.file.quit") to CloseBehaviour.Choice.QUIT,
            messages.text("main.close.cancel") to CloseBehaviour.Choice.STAY,
        ),
        default = CloseBehaviour.Choice.BACKGROUND, escape = CloseBehaviour.Choice.STAY,
    )

    fun tell(text: String) {
        hint(text).showAndWait()
    }

    fun ask(text: String): CloseBehaviour.Choice = question(text).ask()
}
