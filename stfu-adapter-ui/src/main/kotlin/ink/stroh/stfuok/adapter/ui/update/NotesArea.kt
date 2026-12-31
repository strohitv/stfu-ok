package ink.stroh.stfuok.adapter.ui.update

import org.fxmisc.richtext.StyleClassedTextArea
import org.fxmisc.richtext.model.StyleSpansBuilder

/**
 * The release notes (DEC Q397, AC7 P6, P7): their Markdown ([MarkdownNotes]) as read-only RichTextFX text with style
 * classes (styles in release-notes.css), a line's indent as its paragraph class "indent-<level>". A followed link goes
 * to [openLink] (the system browser). JavaFX thread only.
 */
class NotesArea(private val openLink: (String) -> Unit) : StyleClassedTextArea() {
    init {
        isEditable = false
        isWrapText = true
        styleClass += "notes-area"
    }

    /** Shows [markdown]. */
    fun show(markdown: String) {
        val lines = MarkdownNotes.convert(markdown).lines
        replaceText(lines.joinToString("\n") { line -> line.runs.joinToString("") { it.text } })
        val spans = StyleSpansBuilder<Collection<String>>()
        lines.forEachIndexed { index, line ->
            line.runs.forEach { spans.add(it.classes.toList(), it.text.length) }
            if (index < lines.lastIndex) spans.add(emptyList(), 1)
        }
        if (length > 0) setStyleSpans(0, spans.create())
        lines.forEachIndexed { index, line -> setParagraphStyle(index, if (line.indent > 0) listOf("indent-${line.indent}") else emptyList()) }
    }
}
