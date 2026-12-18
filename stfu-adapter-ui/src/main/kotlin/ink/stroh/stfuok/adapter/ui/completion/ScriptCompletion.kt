package ink.stroh.stfuok.adapter.ui.completion

/**
 * Basic autocompletion for the Kotlin scripts and the <<< ... >>> code blocks (owner request, DEC X1, Q233-Q236):
 * what is typed before the caret and what can complete it. No JavaFX here.
 */
class ScriptCompletion {
    /** The identifier part before [caret], "" right after a non-word character; null after ".", in a string or a comment. */
    fun prefixAt(text: String, caret: Int): String? {
        var start = caret
        while (start > 0 && text[start - 1].isWordPart()) start--
        if (start > 0 && text[start - 1] == '.') return null
        val line = text.substring(text.lastIndexOf('\n', start - 1) + 1, start)
        if (inStringOrComment(line)) return null
        return text.substring(start, caret)
    }

    /** Whether the end of [line] is inside a string or after "//", outside strings. */
    private fun inStringOrComment(line: String): Boolean {
        var inString = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                inString && char == '\\' -> index++
                char == '"' -> inString = !inString
                !inString && char == '/' && line.getOrNull(index + 1) == '/' -> return true
            }
            index++
        }
        return inString
    }

    private fun Char.isWordPart() = isLetterOrDigit() || this == '_'
}
