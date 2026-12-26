package ink.stroh.stfuok.adapter.ui.fx

import javafx.scene.control.Alert
import javafx.scene.control.Button
import kotlin.test.Test
import kotlin.test.assertEquals

/** KB3 test 17, DEC Q341 a: a question that is hard to undo answers "Nein" on Enter and on Esc. */
class QuestionsTest {
    @Test
    fun noIsTheDefaultAndTheEscAnswer() {
        val buttons = FxThread.run {
            val question = Questions.yesNo(Alert.AlertType.WARNING, "Warteschlange wirklich leeren?", "Wirklich?", yes = "Ja", no = "Nein")
            listOf(question.yes, question.no).map { type ->
                val button = question.alert.dialogPane.lookupButton(type) as Button
                listOf(button.text, "default=${button.isDefaultButton}", "esc=${button.isCancelButton}")
            } + listOf(listOf(question.alert.title, question.alert.contentText, "${question.alert.headerText}"))
        }

        assertEquals(
            listOf(listOf("Ja", "default=false", "esc=false"), listOf("Nein", "default=true", "esc=true"), listOf("Warteschlange wirklich leeren?", "Wirklich?", "null")),
            buttons,
        )
    }
}
