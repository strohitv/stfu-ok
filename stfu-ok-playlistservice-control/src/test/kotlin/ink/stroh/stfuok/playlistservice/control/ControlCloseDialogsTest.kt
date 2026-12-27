package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.tray.CloseBehaviour
import javafx.scene.control.Button
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC2c test 9, P4: the control program's close hint and question as JavaFX dialogs. */
class ControlCloseDialogsTest {
    private val texts = ControlTexts(Locale.GERMAN)
    private val dialogs = ControlCloseDialogs(texts)

    @Test
    fun theHintHasTheProgramsTitle() {
        val hint = FxThread.run { dialogs.hint("Läuft weiter.").let { listOf(it.title, it.contentText) } }

        assertEquals(listOf(texts.text("window.title"), "Läuft weiter."), hint)
    }

    @Test
    fun theQuestionHasBackgroundAsDefaultAndEscAnswerAndQuit() {
        val seen = FxThread.run {
            val question = dialogs.question("Kein Tray-Symbol zu sehen.")
            question.options.map { (type, choice) ->
                val button = question.alert.dialogPane.lookupButton(type) as Button
                "${button.text} $choice default=${button.isDefaultButton} esc=${button.isCancelButton}"
            } + listOf(question.alert.title)
        }

        assertEquals(
            listOf(
                "Im Hintergrund ${CloseBehaviour.Choice.BACKGROUND} default=true esc=true",
                "Beenden ${CloseBehaviour.Choice.QUIT} default=false esc=false",
                texts.text("window.title"),
            ),
            seen,
        )
    }
}
