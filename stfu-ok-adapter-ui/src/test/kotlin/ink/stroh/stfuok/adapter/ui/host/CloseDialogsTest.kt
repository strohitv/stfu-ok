package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.tray.CloseBehaviour
import javafx.scene.control.Button
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC2c test 8, P4 (KB4 P4): the hint and the close question of the main window as JavaFX dialogs. */
class CloseDialogsTest {
    private val dialogs = CloseDialogs(UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME))

    @Test
    fun theHintHasItsTitleAndText() {
        val hint = FxThread.run { dialogs.hint("Der Uploader läuft im Tray weiter.").let { listOf(it.title, it.contentText, "${it.headerText}") } }

        assertEquals(listOf("Der Uploader läuft weiter", "Der Uploader läuft im Tray weiter.", "null"), hint)
    }

    @Test
    fun theQuestionHasItsThreeAnswersInOrderBackgroundAsDefaultAndStayOnEsc() {
        val seen = FxThread.run {
            val question = dialogs.question("Kein Tray-Symbol zu sehen.")
            question.options.map { (type, choice) ->
                val button = question.alert.dialogPane.lookupButton(type) as Button
                "${button.text} $choice default=${button.isDefaultButton} esc=${button.isCancelButton}"
            } + listOf(question.alert.title, question.alert.contentText)
        }

        assertEquals(
            listOf(
                "Im Hintergrund weiterlaufen ${CloseBehaviour.Choice.BACKGROUND} default=true esc=false",
                "Beenden ${CloseBehaviour.Choice.QUIT} default=false esc=false",
                "Abbrechen ${CloseBehaviour.Choice.STAY} default=false esc=true",
                "Strohis Toolset For Uploads - On Kotlin", "Kein Tray-Symbol zu sehen.",
            ),
            seen,
        )
    }
}
