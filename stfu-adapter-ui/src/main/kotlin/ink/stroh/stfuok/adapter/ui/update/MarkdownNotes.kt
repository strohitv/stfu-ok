package ink.stroh.stfuok.adapter.ui.update

import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListBlock
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.parser.Parser

/** A piece of text with its style classes, and the address it links to, if any. */
data class NoteRun(val text: String, val classes: Set<String> = emptySet(), val link: String? = null)

/** One line of the notes, [indent] levels in. */
data class NoteLine(val runs: List<NoteRun>, val indent: Int = 0)

/** Release notes as styled lines (AC7 P5). */
data class StyledNotes(val lines: List<NoteLine>)

/** Turns the Markdown of release notes (DEC Q397, CommonMark without extensions) into [StyledNotes] (AC7 P5). */
object MarkdownNotes {
    private val parser = Parser.builder().build()

    fun convert(markdown: String): StyledNotes = Lines().apply {
        children(parser.parse(markdown)).filterNot { it is HtmlBlock }.forEach { block ->
            if (lines.isNotEmpty()) end(0)
            block(block, 0)
        }
    }.let { StyledNotes(it.lines) }

    private val WEB = listOf("http://", "https://", "mailto:")

    private fun children(parent: Node): List<Node> = generateSequence(parent.firstChild) { it.next }.toList()

    private class Lines {
        val lines = mutableListOf<NoteLine>()
        private val runs = mutableListOf<NoteRun>()
        private var indent = 0

        /** Classes every run gets here ("quote" inside a block quote). */
        private var around = emptySet<String>()

        /** The address of the link being added, if any. */
        private var link: String? = null

        /** Ends the current line (an empty one when nothing was added). */
        fun end(indent: Int = this.indent) {
            lines += NoteLine(runs.toList(), indent)
            runs.clear()
        }

        fun add(text: String, own: Set<String>) {
            val classes = own + around
            val last = runs.lastOrNull()
            if (last != null && last.classes == classes && last.link == link) runs[runs.lastIndex] = last.copy(text = last.text + text) else runs += NoteRun(text, classes, link)
        }

        fun block(node: Node, indent: Int) {
            this.indent = indent
            when (node) {
                is Heading -> line(node, setOf("h${node.level.coerceAtMost(3)}"))
                is Paragraph -> line(node, emptySet(), keepLines = table(node))
                is BulletList -> items(node, indent) { "• " }
                is OrderedList -> items(node, indent) { "${(node.markerStartNumber ?: 1) + it}. " }
                is FencedCodeBlock -> code(node.literal)
                is IndentedCodeBlock -> code(node.literal)
                is BlockQuote -> quote(node, indent)
            }
        }

        private fun code(literal: String) = literal.removeSuffix("\n").split("\n").forEach {
            add(it, setOf("code-block"))
            end()
        }

        private fun quote(node: BlockQuote, indent: Int) {
            val outside = around
            around = around + "quote"
            children(node).forEachIndexed { index, block ->
                if (index > 0) end(indent + 1)
                block(block, indent + 1)
            }
            around = outside
        }

        /** A paragraph whose every line starts with "|" is a table (not CommonMark): it keeps its lines. */
        private fun table(paragraph: Paragraph): Boolean {
            val starts = listOf(paragraph.firstChild) + children(paragraph).filterIsInstance<SoftLineBreak>().map { it.next }
            return starts.all { it is Text && it.literal.startsWith("|") }
        }

        private fun line(node: Node, classes: Set<String>, keepLines: Boolean = false) {
            inline(node, classes, keepLines)
            end()
        }

        /** Each item on its own line after its [marker]; what follows its first paragraph one level further in. */
        private fun items(list: ListBlock, indent: Int, marker: (Int) -> String) = children(list).forEachIndexed { index, item ->
            add(marker(index), emptySet())
            val parts = children(item)
            val first = parts.firstOrNull() as? Paragraph
            this.indent = indent
            if (first != null) line(first, emptySet()) else end()
            parts.drop(if (first != null) 1 else 0).forEach { block(it, indent + 1) }
        }

        /** Only web and mail addresses are links (as in the WebView before, DEC Q224). */
        private fun linked(node: Link, classes: Set<String>) {
            link = node.destination
            inline(node, classes + "link")
            link = null
        }

        /** HTML is left out (its text between tags stays); an image gives its alt text; [keepLines]: a soft break ends the line. */
        fun inline(parent: Node, classes: Set<String>, keepLines: Boolean = false): Unit = children(parent).forEach { node ->
            when (node) {
                is Text -> add(node.literal, classes)
                is StrongEmphasis -> inline(node, classes + "strong", keepLines)
                is Emphasis -> inline(node, classes + "em", keepLines)
                is Code -> add(node.literal, classes + "code")
                is Link -> if (WEB.any(node.destination::startsWith)) linked(node, classes) else inline(node, classes, keepLines)
                is Image -> inline(node, classes, keepLines)
                is SoftLineBreak -> if (keepLines) end() else add(" ", classes)
                is HardLineBreak -> end()
            }
        }
    }
}
