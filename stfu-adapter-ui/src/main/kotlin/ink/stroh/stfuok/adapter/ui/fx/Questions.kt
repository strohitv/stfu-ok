package ink.stroh.stfuok.adapter.ui.fx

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
}
