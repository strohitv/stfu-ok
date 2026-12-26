package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.stage.Modality
import javafx.stage.Stage
import kotlin.test.Test
import kotlin.test.assertEquals

/** Old W4 "Template zum Einspielen auswählen": the names, "Einspielen" hands the index, "Abbrechen" nothing. */
class SelectTemplateDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<SelectTemplateController>()
    private val dialogs = SelectTemplateDialogs(
        FxmlViews(messages) { SelectTemplateController().also { controllers += it } }, messages, stages = { Stage().also { stages += it } },
    )

    @Test
    fun applyHandsTheChosenIndexAndCancelNothing() {
        val chosen = mutableListOf<Int>()
        val shown = FxThread.run {
            dialogs.open(null, listOf("LP", "Vlog")) { chosen += it }
            val controller = controllers.single()
            val opened = listOf(stages.single().title, "${stages.single().modality}", controller.explanation.text, "${controller.templates.items}")
            controller.applyButton.fire()
            controller.templates.selectionModel.select(1)
            controller.applyButton.fire()
            dialogs.open(null, listOf("LP")) { chosen += it }
            controllers.last().cancelButton.fire()
            opened + "${stages.first().isShowing}" + "${stages.last().isShowing}"
        }

        assertEquals(
            listOf(
                "Template zum Einspielen auswählen", "${Modality.WINDOW_MODAL}",
                "Bitte wähle ein Template aus, das in die ausgewählten Videos eingefügt werden soll.", "[LP, Vlog]", "false", "false",
            ),
            shown,
        )
        assertEquals(listOf(1), chosen)
    }

    /** KB3 tests 8 and 16: Enter and Strg+S "Einspielen", Esc "Abbrechen". */
    @Test
    fun theKeysOfTheDialog() {
        val fired = FxThread.run {
            dialogs.open(null, listOf("LP")) {}
            controllers.single().templates.selectionModel.select(0)
            ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                fired(stages.single().scene, key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.S), key(javafx.scene.input.KeyCode.ESCAPE))
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("applyButton", "applyButton", "cancelButton"), fired)
    }
}
