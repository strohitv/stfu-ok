package ink.stroh.stfuok.keys

import javafx.scene.control.Alert
import javafx.scene.control.Button
import javafx.scene.control.ButtonBar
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

    /** AC2c P4: a question with several answers keeps their order, has one default and one Esc answer. */
    @Test
    fun aChoiceKeepsItsOrderAndHasItsDefaultAndItsEscAnswer() {
        val seen = FxThread.run {
            val choice = Questions.choice(
                Alert.AlertType.CONFIRMATION, "STFU-OK", "Im Hintergrund weiterlaufen?",
                listOf("Im Hintergrund weiterlaufen" to 1, "Beenden" to 2, "Abbrechen" to 3), default = 1, escape = 3,
            )
            val bar = choice.alert.dialogPane.lookup(".button-bar") as ButtonBar
            choice.options.map { (type, _) ->
                val button = choice.alert.dialogPane.lookupButton(type) as Button
                listOf(button.text, "default=${button.isDefaultButton}", "esc=${button.isCancelButton}")
            } + listOf(listOf(choice.alert.title, choice.alert.contentText, "order=${bar.buttonOrder}"))
        }

        assertEquals(
            listOf(
                listOf("Im Hintergrund weiterlaufen", "default=true", "esc=false"), listOf("Beenden", "default=false", "esc=false"),
                listOf("Abbrechen", "default=false", "esc=true"), listOf("STFU-OK", "Im Hintergrund weiterlaufen?", "order="),
            ),
            seen,
        )
    }

    @Test
    fun aChoiceAnswersWithTheValueOfTheButtonAndWithTheEscAnswerWhenClosed() {
        val answers = FxThread.run {
            val choice = Questions.choice(Alert.AlertType.CONFIRMATION, "STFU-OK", "?", listOf("Im Hintergrund" to "background", "Beenden" to "quit"), default = "background", escape = "background")
            listOf(choice.answerFor(choice.options[1].first), choice.answerFor(choice.options[0].first), choice.answerFor(null))
        }

        assertEquals(listOf("quit", "background", "background"), answers)
    }
}
