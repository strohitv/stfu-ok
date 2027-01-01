package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.event.Event
import javafx.geometry.Point2D
import javafx.scene.Cursor
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.layout.VBox
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.input.Clipboard
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.Stage
import ink.stroh.stfuok.keys.KeyProbe
import ink.stroh.stfuok.keys.Keys
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC7 P6, P7: the release notes in a read-only RichTextFX area; links open by click and by Enter. */
class NotesAreaTest {
    private val links = mutableListOf<String>()

    /** A shown area with [markdown]; JavaFX thread only. */
    private fun shown(markdown: String): NotesArea = NotesArea { links += it }.also { area ->
        area.show(markdown)
        Stage().apply {
            scene = Scene(area, 400.0, 200.0)
            show()
        }
        area.applyCss()
        area.layout()
    }

    /** Where the character at [index] is, in the area's coordinates. */
    private fun NotesArea.middleOf(index: Int): Point2D {
        val bounds = screenToLocal(getCharacterBoundsOnScreen(index, index + 1).get())
        return Point2D(bounds.centerX, bounds.centerY)
    }

    private fun NotesArea.click(at: Point2D) = mouse(MouseEvent.MOUSE_CLICKED, at)

    private fun NotesArea.mouse(type: javafx.event.EventType<MouseEvent>, at: Point2D) = Event.fireEvent(
        this,
        MouseEvent(type, at.x, at.y, 0.0, 0.0, MouseButton.PRIMARY, 1, false, false, false, false, false, false, false, true, false, true, null),
    )

    /**
     * BUG6 test 11 (DEC Q406 a): UI Automation got the area as a nameless Pane (JavaFX's default role); as a read-only
     * text area Windows names it by its label and asks for its text, selection and caret.
     */
    @Test
    fun theAreaAnswersAsAReadOnlyTextArea() {
        val answers = FxThread.run {
            val area = shown("# Neu\n\nText")
            area.selectRange(5, 9)
            listOf(
                javafx.scene.AccessibleAttribute.ROLE, javafx.scene.AccessibleAttribute.EDITABLE, javafx.scene.AccessibleAttribute.TEXT,
                javafx.scene.AccessibleAttribute.SELECTION_START, javafx.scene.AccessibleAttribute.SELECTION_END,
                javafx.scene.AccessibleAttribute.CARET_OFFSET,
            ).map { area.queryAccessibleAttribute(it) }.also { area.scene.window.hide() }
        }

        assertEquals(listOf(javafx.scene.AccessibleRole.TEXT_AREA, false, "Neu\n\nText", 5, 9, 9), answers)
    }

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

    /** AC7 test 17. */
    @Test
    fun aClickOnALinkOpensItAndOneBesideItNothing() {
        FxThread.run {
            val area = shown("Mehr: [hier](https://example.org/neu)")
            area.click(area.middleOf(0))
            area.click(area.middleOf(7))
        }

        assertEquals(listOf("https://example.org/neu"), links)
    }

    /** AC7 test 18 (P7): elsewhere Enter does what it does in the rest of the dialog (DEC Q385 a). */
    @Test
    fun enterWithTheCaretInALinkOpensItAndElsewhereReachesTheDefaultButton() {
        val fired = FxThread.run {
            val area = NotesArea { links += it }.apply {
                id = "notes"
                show("Mehr: [hier](https://example.org/neu)")
            }
            val close = Button("Schließen").apply { isDefaultButton = true }
            val scene = Scene(VBox(area, close), 400.0, 200.0)
            Stage().apply {
                this.scene = scene
                show()
            }
            area.moveTo(7)
            val inLink = KeyProbe.fired(scene, KeyProbe.key(KeyCode.ENTER, on = "notes"))
            area.moveTo(2)
            inLink + KeyProbe.fired(scene, KeyProbe.key(KeyCode.ENTER, on = "notes"))
        }

        assertEquals(listOf("-", "Schließen"), fired)
        assertEquals(listOf("https://example.org/neu"), links)
    }

    /** AC7 test 19. */
    @Test
    fun thePointerIsAHandOverALinkAndTheTextPointerElsewhere() {
        val cursors = FxThread.run {
            val area = shown("Mehr: [hier](https://example.org/neu)")
            area.mouse(MouseEvent.MOUSE_MOVED, area.middleOf(7))
            val overLink = area.cursor
            area.mouse(MouseEvent.MOUSE_MOVED, area.middleOf(1))
            listOf(overLink, area.cursor)
        }

        assertEquals(listOf(Cursor.HAND, Cursor.TEXT), cursors)
    }

    /** AC7 test 20: no keyboard trap (WCAG 2.1.2). */
    @Test
    fun tabAndShiftTabLeaveTheArea() {
        val focused = FxThread.run {
            val area = NotesArea { links += it }.apply { show("Neu") }
            val before = Button("vorher")
            val after = Button("nachher")
            val scene = Scene(VBox(before, area, after), 400.0, 200.0)
            Stage().apply {
                this.scene = scene
                show()
            }
            fun tab(shift: Boolean): String? {
                area.requestFocus()
                Event.fireEvent(area, KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB, shift, false, false, false))
                return (scene.focusOwner as? Button)?.text
            }
            listOf(tab(shift = false), tab(shift = true))
        }

        assertEquals(listOf("nachher", "vorher"), focused)
    }

    /** AC7 test 21. */
    @Test
    fun ctrlCCopiesTheSelectedText() {
        val copied = FxThread.run {
            val area = shown("Neu in **1.2**")
            area.requestFocus()
            area.selectRange(0, 3)
            Keys.press(area, KeyCode.C, shortcut = true)
            Clipboard.getSystemClipboard().string
        }

        assertEquals("Neu", copied)
    }
}
