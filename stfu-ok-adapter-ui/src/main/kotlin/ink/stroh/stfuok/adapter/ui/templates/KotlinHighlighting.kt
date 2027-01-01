package ink.stroh.stfuok.adapter.ui.templates

import org.fxmisc.richtext.model.StyleSpans
import org.fxmisc.richtext.model.StyleSpansBuilder

/**
 * Kotlin highlighting for the script editor (DEC QL16, Q172): comments, strings, keywords and numbers as the style
 * classes "comment", "string", "keyword" and "number" (script-editor.css); everything else stays plain. A regex is
 * enough for scripts this size; it does not parse Kotlin.
 */
object KotlinHighlighting {
    private val KEYWORDS = listOf(
        "as", "break", "by", "catch", "class", "continue", "do", "else", "false", "finally", "for", "fun", "if", "import", "in",
        "interface", "is", "null", "object", "override", "private", "return", "super", "this", "throw", "true", "try", "val",
        "var", "when", "while",
    )

    private val PATTERN = Regex(
        listOf(
            "(?<comment>//[^\\n]*|/\\*[\\s\\S]*?\\*/)",
            "(?<string>\"\"\"[\\s\\S]*?\"\"\"|\"(?:[^\"\\\\\\n]|\\\\.)*\")",
            "(?<keyword>\\b(?:${KEYWORDS.joinToString("|")})\\b)",
            "(?<number>\\b\\d+(?:\\.\\d+)?[LfF]?\\b)",
        ).joinToString("|"),
    )

    private val STYLES = listOf("comment", "string", "keyword", "number")

    fun spans(text: String): StyleSpans<Collection<String>> {
        val builder = StyleSpansBuilder<Collection<String>>()
        var end = 0
        for (match in PATTERN.findAll(text)) {
            if (match.range.first > end) builder.add(emptyList(), match.range.first - end)
            val style = STYLES.first { match.groups[it] != null }
            builder.add(listOf(style), match.value.length)
            end = match.range.last + 1
        }
        if (end < text.length || end == 0) builder.add(emptyList(), text.length - end)
        return builder.create()
    }
}
