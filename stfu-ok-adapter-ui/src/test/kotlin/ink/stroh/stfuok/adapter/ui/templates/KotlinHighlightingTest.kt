package ink.stroh.stfuok.adapter.ui.templates

import kotlin.test.Test
import kotlin.test.assertEquals

/** The script editor's Kotlin highlighting (DEC QL16, Q172): keywords, strings, comments and numbers as style classes. */
class KotlinHighlightingTest {
    private fun spans(text: String) = KotlinHighlighting.spans(text).map { "${it.style.joinToString()}:${it.length}" }

    @Test
    fun keywordsStringsCommentsAndNumbersGetTheirStyles() {
        assertEquals(
            listOf("keyword:3", ":5", "string:7", ":1", "comment:4", ":1", "number:2", ":1", "keyword:3", ":1"),
            spans("val x = \"a \\\"b\" // c\n42 fun "),
        )
    }

    /** A keyword inside a word or a string stays plain; a block comment spans lines. */
    @Test
    fun keywordsInsideWordsAndStringsStayPlainAndBlockCommentsSpanLines() {
        assertEquals(listOf(":9", "string:5", ":1", "comment:9"), spans("valueFun \"val\" /* a\nb */"))
    }
}
