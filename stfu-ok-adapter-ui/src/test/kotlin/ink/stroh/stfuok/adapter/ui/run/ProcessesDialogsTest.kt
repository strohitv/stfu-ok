package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.outbound.ProcessInfo
import javafx.stage.Modality
import javafx.stage.Stage
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog "Prozesse wählen" (old W10, DEC Q212): modal; "Bestätigen" gives the ticks, "Abbrechen" none. */
class ProcessesDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val runs = RecordingRunControl().apply {
        running += ProcessInfo(8, "obs", "OBS Studio")
        running += ProcessInfo(9, "vlc", "VLC")
    }
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<ProcessesController>()
    private val chosen = mutableListOf<Set<Long>>()
    private val dialogs = ProcessesDialogs(
        FxmlViews(messages) { ProcessesController().also { controllers += it } },
        messages,
        { ProcessesModel(runs, now, now) },
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun confirmGivesTheTickedProgramsAndCancelGivesNone() {
        val states = FxThread.run {
            dialogs.open(null, setOf(8L)) { chosen += it }
            val stage = stages.single()
            val controller = controllers.single()
            val opened = listOf(stage.title, "${stage.modality}", "${stage.isShowing}", "${controller.table.items.size}")
            controller.table.items[1].chosen.set(true)
            controller.confirmButton.fire()
            val afterConfirm = stage.isShowing
            dialogs.open(null, setOf(8L)) { chosen += it }
            controllers.last().cancelButton.fire()
            opened + listOf("$afterConfirm", "${stages.last().isShowing}")
        }

        assertEquals(listOf("Prozesse wählen", "${Modality.WINDOW_MODAL}", "true", "2", "false", "false"), states)
        assertEquals(listOf(setOf(8L, 9L), emptySet()), chosen)
    }

    /**
     * DEC Q396 a: Windows gives the focus to a row's first cell, the tick, which has no text; it is read by its row
     * (the program and its description), its check box gives its state.
     */
    @Test
    fun aTickIsReadByItsProgram() {
        val names = FxThread.run {
            dialogs.open(null, emptySet()) {}
            val root = stages.single().scene.root.apply { applyCss(); layout() }
            root.lookupAll(".check-box-table-cell").filterIsInstance<javafx.scene.control.TableCell<*, *>>()
                .filter { it.index in 0..1 }.sortedBy { it.index }
                .map { it.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT) }.also { stages.single().close() }
        }

        assertEquals(listOf("obs, OBS Studio", "vlc, VLC"), names)
    }

    /** BUG6 test 7 (DEC "Answers to the BUG6 questions", Q405 a): Tab can reach a row's check box; it is named too. */
    @Test
    fun aTicksCheckBoxIsReadByItsProgram() {
        val names = FxThread.run {
            dialogs.open(null, emptySet()) {}
            val root = stages.single().scene.root.apply { applyCss(); layout() }
            root.lookupAll(".check-box-table-cell").filterIsInstance<javafx.scene.control.TableCell<*, *>>()
                .filter { it.index in 0..1 }.sortedBy { it.index }
                .map { (it.graphic as javafx.scene.control.CheckBox).queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT) }
                .also { stages.single().close() }
        }

        assertEquals(listOf("obs, OBS Studio", "vlc, VLC"), names)
    }

    /** KB3 tests 25 and 26: Strg+R and F5 "Aktualisieren", Enter and Strg+S "Bestätigen", Esc "Abbrechen". */
    @Test
    fun theKeysOfTheDialog() {
        val fired = FxThread.run {
            dialogs.open(null, emptySet()) {}
            ink.stroh.stfuok.keys.KeyProbe.run {
                fired(
                    stages.single().scene, shortcut(javafx.scene.input.KeyCode.R), key(javafx.scene.input.KeyCode.F5), key(javafx.scene.input.KeyCode.ENTER),
                    shortcut(javafx.scene.input.KeyCode.S), key(javafx.scene.input.KeyCode.ESCAPE),
                )
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("refreshButton", "refreshButton", "confirmButton", "confirmButton", "cancelButton"), fired)
    }
}
