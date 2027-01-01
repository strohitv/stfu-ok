package ink.stroh.stfuok.adapter.ui.update

import javafx.scene.AccessibleAttribute
import javafx.scene.AccessibleRole
import javafx.scene.Cursor
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCombination
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import org.fxmisc.richtext.StyleClassedTextArea
import org.fxmisc.richtext.model.StyleSpansBuilder
import org.fxmisc.wellbehaved.event.EventPattern
import org.fxmisc.wellbehaved.event.InputMap
import org.fxmisc.wellbehaved.event.Nodes

/**
 * The release notes (DEC Q397, AC7 P6, P7): their Markdown ([MarkdownNotes]) as read-only RichTextFX text with style
 * classes (styles in release-notes.css), a line's indent as its paragraph class "indent-<level>". A followed link goes
 * to [openLink] (the system browser). JavaFX thread only.
 */
class NotesArea(private val openLink: (String) -> Unit) : StyleClassedTextArea() {
    /** The links of the shown notes: where each is in the text, and its address. */
    private var links = emptyList<Pair<IntRange, String>>()

    init {
        isEditable = false
        isWrapText = true
        styleClass += "notes-area"
        stylesheets += NotesArea::class.java.getResource("/ui/components/release-notes.css")!!.toExternalForm()
        addEventHandler(MouseEvent.MOUSE_CLICKED) { event ->
            if (event.button == MouseButton.PRIMARY && event.isStillSincePress) linkAt(event)?.let(openLink)
        }
        addEventHandler(MouseEvent.MOUSE_MOVED) { event -> cursor = if (linkAt(event) != null) Cursor.HAND else Cursor.TEXT }
        // Enter opens the link the caret is in; elsewhere it is not consumed, so the dialog's default button gets it.
        // Tab and Shift+Tab are not consumed either: they move the focus on (no keyboard trap, WCAG 2.1.2).
        val enter = EventPattern.keyPressed(KeyCode.ENTER)
        Nodes.addInputMap(
            this,
            InputMap.sequence(
                InputMap.consume(enter.onlyIf { linkAt(caretPosition) != null }) { linkAt(caretPosition)?.let(openLink) },
                InputMap.ignore(enter),
                InputMap.ignore(EventPattern.keyPressed(KeyCode.TAB, KeyCombination.SHIFT_ANY)),
            ),
        )
    }

    init {
        accessibleRole = AccessibleRole.TEXT_AREA
    }

    /**
     * DEC Q406 a: a read-only text area for UI Automation, which names it by its label (Windows got JavaFX's default
     * role as a nameless Pane); its text, selection and caret.
     */
    override fun queryAccessibleAttribute(attribute: AccessibleAttribute, vararg parameters: Any?): Any? = when (attribute) {
        AccessibleAttribute.EDITABLE -> false
        AccessibleAttribute.TEXT -> text
        AccessibleAttribute.SELECTION_START -> selection.start
        AccessibleAttribute.SELECTION_END -> selection.end
        AccessibleAttribute.CARET_OFFSET -> caretPosition
        else -> super.queryAccessibleAttribute(attribute, *parameters)
    }

    private fun linkAt(index: Int): String? = links.firstOrNull { index in it.first }?.second

    /** The link under the mouse, if any. */
    private fun linkAt(event: MouseEvent): String? = hit(event.x, event.y).characterIndex.let { if (it.isPresent) linkAt(it.asInt) else null }

    /** Shows [markdown]. */
    fun show(markdown: String) {
        val lines = MarkdownNotes.convert(markdown).lines
        replaceText(lines.joinToString("\n") { line -> line.runs.joinToString("") { it.text } })
        val spans = StyleSpansBuilder<Collection<String>>()
        val found = mutableListOf<Pair<IntRange, String>>()
        var at = 0
        lines.forEachIndexed { index, line ->
            line.runs.forEach { run ->
                spans.add(run.classes.toList(), run.text.length)
                run.link?.let { found += (at until at + run.text.length) to it }
                at += run.text.length
            }
            if (index < lines.lastIndex) spans.add(emptyList(), 1).also { at++ }
        }
        links = found
        if (length > 0) setStyleSpans(0, spans.create())
        lines.forEachIndexed { index, line -> setParagraphStyle(index, if (line.indent > 0) listOf("indent-${line.indent}") else emptyList()) }
    }
}
