package ink.stroh.stfuok.adapter.ui.update

import org.commonmark.node.Heading
import org.commonmark.node.Node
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

    fun convert(markdown: String): StyledNotes {
        val lines = mutableListOf<NoteLine>()
        blocks(parser.parse(markdown)).forEach { block ->
            if (lines.isNotEmpty()) lines += NoteLine(emptyList())
            if (block is Heading) lines += NoteLine(runs(block, setOf("h${block.level.coerceAtMost(3)}")))
        }
        return StyledNotes(lines)
    }

    private fun blocks(parent: Node): List<Node> = generateSequence(parent.firstChild) { it.next }.toList()

    private fun runs(parent: Node, classes: Set<String>): List<NoteRun> = blocks(parent).mapNotNull { node ->
        (node as? Text)?.let { NoteRun(it.literal, classes) }
    }
}
