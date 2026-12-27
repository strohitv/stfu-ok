package ink.stroh.stfuok.keys

import javafx.scene.control.Alert
import javafx.scene.control.Button
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType

/**
 * Yes/no questions made in code (KB3, DEC Q341 a): for questions that are hard to undo, "Nein" is the default button
 * (Enter) and the Esc answer, so Enter pressed by habit changes nothing.
 */
object Questions {
    class Question(val alert: Alert, val yes: ButtonType, val no: ButtonType) {
        /** Shows the question and waits; true for "Ja". */
        fun ask(): Boolean = alert.showAndWait().orElse(no) == yes
    }

    fun yesNo(type: Alert.AlertType, title: String, text: String, yes: String, no: String): Question {
        val yesType = ButtonType(yes, ButtonBar.ButtonData.YES)
        val noType = ButtonType(no, ButtonBar.ButtonData.NO)
        val alert = Alert(type, text, yesType, noType).apply {
            this.title = title
            headerText = null
        }
        (alert.dialogPane.lookupButton(yesType) as Button).isDefaultButton = false
        (alert.dialogPane.lookupButton(noType) as Button).isDefaultButton = true
        return Question(alert, yesType, noType)
    }

    /** A question with several answers in a fixed order (AC2c P4). */
    class Choice<T>(val alert: Alert, val options: List<Pair<ButtonType, T>>, private val escape: T) {
        /** Shows the question and waits; closed without a button (Esc) it is the Esc answer. */
        fun ask(): T = answerFor(alert.showAndWait().orElse(null))

        internal fun answerFor(button: ButtonType?): T = options.firstOrNull { it.first == button }?.second ?: escape
    }

    /**
     * The [options] as buttons in their order on every system, [default] on Enter and [escape] on Esc (its button is
     * the cancel button).
     */
    fun <T> choice(type: Alert.AlertType, title: String, text: String, options: List<Pair<String, T>>, default: T, escape: T): Choice<T> {
        val types = options.map { (label, value) ->
            ButtonType(label, if (value == escape) ButtonBar.ButtonData.CANCEL_CLOSE else ButtonBar.ButtonData.OTHER) to value
        }
        val alert = Alert(type, text, *types.map { it.first }.toTypedArray()).apply {
            this.title = title
            headerText = null
        }
        (alert.dialogPane.lookup(".button-bar") as ButtonBar).buttonOrder = ButtonBar.BUTTON_ORDER_NONE
        types.forEach { (buttonType, value) -> (alert.dialogPane.lookupButton(buttonType) as Button).isDefaultButton = value == default }
        return Choice(alert, types, escape)
    }
}
