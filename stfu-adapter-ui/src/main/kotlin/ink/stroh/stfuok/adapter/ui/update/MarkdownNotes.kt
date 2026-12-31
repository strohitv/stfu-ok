package ink.stroh.stfuok.adapter.ui.update

import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.Node
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.parser.Parser

/** A piece of text with its style classes. */
data class NoteRun(val text: String, val classes: Set<String> = emptySet())

/** One line of the notes. */
data class NoteLine(val runs: List<NoteRun>)

/** Release notes as styled lines (AC7 P5). */
data class StyledNotes(val lines: List<NoteLine>)

/** Turns the Markdown of release notes (DEC Q397, CommonMark without extensions) into [StyledNotes] (AC7 P5). */
object MarkdownNotes {
    private val parser = Parser.builder().build()

    fun convert(markdown: String): StyledNotes = Lines().apply {
        children(parser.parse(markdown)).forEach { block ->
            if (lines.isNotEmpty()) end()
            when (block) {
                is Heading -> inline(block, setOf("h${block.level.coerceAtMost(3)}"))
                is Paragraph -> inline(block, emptySet())
            }
            end()
        }
    }.let { StyledNotes(it.lines) }

    private fun children(parent: Node): List<Node> = generateSequence(parent.firstChild) { it.next }.toList()

    private class Lines {
        val lines = mutableListOf<NoteLine>()
        private val runs = mutableListOf<NoteRun>()

        /** Ends the current line (an empty one when nothing was added). */
        fun end() {
            lines += NoteLine(runs.toList())
            runs.clear()
        }

        fun add(text: String, classes: Set<String>) {
            val last = runs.lastOrNull()
            if (last != null && last.classes == classes) runs[runs.lastIndex] = last.copy(text = last.text + text) else runs += NoteRun(text, classes)
        }

        fun inline(parent: Node, classes: Set<String>): Unit = children(parent).forEach { node ->
            when (node) {
                is Text -> add(node.literal, classes)
                is StrongEmphasis -> inline(node, classes + "strong")
                is Emphasis -> inline(node, classes + "em")
                is Code -> add(node.literal, classes + "code")
                is SoftLineBreak -> add(" ", classes)
                is HardLineBreak -> end()
            }
        }
    }
}
