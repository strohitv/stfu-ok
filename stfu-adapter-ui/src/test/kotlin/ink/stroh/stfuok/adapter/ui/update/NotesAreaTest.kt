package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.event.Event
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC7 P6, P7: the release notes in a read-only RichTextFX area; links open by click and by Enter. */
class NotesAreaTest {
    private val links = mutableListOf<String>()

    /** AC7 test 16. */
    @Test
    fun theAreaShowsTheStyledTextAndCannotBeEdited() {
        val shown = FxThread.run {
            val area = NotesArea { links += it }.apply { show("# Neu\n\n**fett**\n\n- a\n  - b") }
            Event.fireEvent(area, KeyEvent(KeyEvent.KEY_TYPED, "x", "x", KeyCode.UNDEFINED, false, false, false, false))
            listOf(
                area.text, area.getStyleOfChar(0).joinToString(), area.getStyleOfChar(5).joinToString(),
                area.getParagraph(5).paragraphStyle.joinToString(), area.isEditable,
            )
        }

        assertEquals(listOf("Neu\n\nfett\n\n• a\n• b", "h1", "strong", "indent-1", false), shown)
    }
}
