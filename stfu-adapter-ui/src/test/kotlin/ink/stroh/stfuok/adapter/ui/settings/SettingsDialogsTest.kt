package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import javafx.scene.control.Button
import javafx.stage.Modality
import javafx.stage.Stage
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The settings dialog as a window (DEC Q151, P6, P7): opened with the stored values, closed by saving or the user. */
class SettingsDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val port = FakeSettingsPort()
    private val reported = mutableListOf<String>()
    private val stages = mutableListOf<Stage>()
    private val dialogs = SettingsDialogs(
        FxmlViews(messages) { SettingsController() },
        messages,
        { SettingsModel(port, ink.stroh.stfuok.adapter.ui.update.FakeUpdatePort(), messages, now, now) },
        showError = { reported += "error $it" },
        showHint = { reported += "hint $it" },
        stages = { Stage().also { stages += it } },
    )

    private fun save(stage: Stage) = stage.scene.root.lookupAll(".button").map { it as Button }.first { it.text == "Speichern" }.fire()

    @Test
    fun theDialogOpensModalWithItsTitleAndClosesAfterSaving() {
        val opened = FxThread.run {
            dialogs.open(null)
            stages.single().let { listOf(it.title, it.isShowing, it.modality) }
        }
        val showing = FxThread.run {
            save(stages.single())
            stages.single().isShowing
        }

        assertEquals(listOf("Einstellungen", true, Modality.WINDOW_MODAL), opened)
        assertEquals(false, showing)
        assertEquals(listOf("settings", "saveSettings"), port.calls)
    }

    /** DEC P7: a refused save shows the error and the dialog stays open. */
    @Test
    fun aRefusedSaveShowsTheErrorAndStaysOpen() {
        port.saveRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))

        val showing = FxThread.run {
            dialogs.open(null)
            save(stages.single())
            stages.single().isShowing
        }

        assertEquals(true, showing)
        assertEquals(listOf("error " + messages.text(port.saveRefusal!!.message)), reported)
    }

    /** DEC P7: a failed read shows the error and no window. */
    @Test
    fun aFailedReadShowsTheErrorAndNoWindow() {
        port.readRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("READ"))

        val showing = FxThread.run {
            dialogs.open(null)
            stages.map { it.isShowing }
        }

        assertEquals(listOf(false), showing)
        assertEquals(listOf("error " + messages.text(port.readRefusal!!.message)), reported)
    }

    /** DEC Q242: saving another language shows the restart hint in that language and closes. */
    @Test
    fun savingAnotherLanguageShowsTheRestartHint() {
        val showing = FxThread.run {
            dialogs.open(null)
            (stages.single().scene.root.lookup("#language") as javafx.scene.control.ComboBox<*>).let {
                @Suppress("UNCHECKED_CAST")
                (it as javafx.scene.control.ComboBox<String>).value = "en"
            }
            save(stages.single())
            stages.single().isShowing
        }

        assertEquals(false, showing)
        assertEquals(listOf("hint The language will be applied at the next start."), reported)
    }
}
