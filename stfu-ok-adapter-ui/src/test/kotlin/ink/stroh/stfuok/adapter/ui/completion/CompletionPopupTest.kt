package ink.stroh.stfuok.adapter.ui.completion

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.event.Event
import javafx.scene.Scene
import javafx.scene.control.TextField
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q235: Ctrl+Space or two typed letters open the list; Enter/Tab insert, Esc closes, arrows move. */
class CompletionPopupTest {
    private fun press(field: TextField, code: KeyCode, control: Boolean = false) =
        Event.fireEvent(field, KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, control, false, false))

    @Test
    fun theKeysOpenMoveInsertAndClose() {
        val result = FxThread.run {
            val field = TextField()
            Stage().apply { scene = Scene(StackPane(field)) }.show()
            val popup = CompletionPopup.install(TextInputTarget(field), ScriptCompletion(), fields = { emptyList() }, codeBlocksOnly = false)
            field.text = "x = Rea"
            field.positionCaret(7)
            press(field, KeyCode.SPACE, control = true)
            val opened = popup.labels()
            press(field, KeyCode.ENTER)
            val inserted = field.text to field.caretPosition
            field.text = "x = filen"
            field.positionCaret(9)
            press(field, KeyCode.SPACE, control = true)
            press(field, KeyCode.DOWN)
            press(field, KeyCode.TAB)
            val moved = field.text
            field.text = "y = fo"
            field.positionCaret(6)
            popup.textTyped()
            val auto = popup.isShowing
            press(field, KeyCode.ESCAPE)
            listOf(opened, inserted, moved, auto, popup.isShowing)
        }

        assertEquals(listOf(listOf("ReadFile(path)", "readFile(path)"), "x = ReadFile()" to 13, "x = filenameext", true, false), result)
    }
}
