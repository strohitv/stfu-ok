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

    /**
     * What completes the word before [caret]: the built-ins, the constants and the template's [fields] first, then
     * Kotlin keywords and the names used in [text], each alphabetical ignoring case; empty where [prefixAt] is null.
     */
    fun candidates(text: String, caret: Int, fields: List<String>): List<Completion> {
        val prefix = prefixAt(text, caret) ?: return emptyList()
        fun matches(name: String) = name.startsWith(prefix, ignoreCase = true) && name != prefix
        val api = (BUILT_INS + (CONSTANTS + fields).map { Completion(it, it) }).filter { matches(it.name) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        val apiNames = api.map { it.name }.toSet()
        val used = WORD.findAll(text).map { it.value }.filter { it != prefix }.toSet()
        val rest = (KEYWORDS + used).filter { matches(it) && it !in apiNames }.distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)
            .map { Completion(it, it) }
        return api + rest
    }

    /** The text after accepting [completion] for the word before [caret], and the new caret. */
    fun accept(text: String, caret: Int, completion: Completion): Pair<String, Int> {
        val start = caret - (prefixAt(text, caret)?.length ?: 0)
        val changed = text.substring(0, start) + completion.insert + text.substring(caret)
        return changed to start + completion.insert.length - completion.caretBack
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

    companion object {
        /** DEC Q233: a template text field completes only inside an open <<< ... >>> block. */
        fun inCodeBlock(text: String, caret: Int): Boolean {
            val before = text.substring(0, caret)
            val open = before.lastIndexOf("<<<")
            return open >= 0 && before.indexOf(">>>", open) < 0
        }

        private val WORD = Regex("[A-Za-z_][A-Za-z0-9_]*")
        private val BUILT_INS = listOf(
            "ReadFile(path)", "readFile(path)", "FindNumber(input, numberToFind)", "findNumber(input, numberToFind)",
            "RemoveLeadingZeros(input)", "removeLeadingZeros(input)",
        ).map { label -> Completion(label, label.substringBefore('(') + "()", caretBack = 1) }
        private val CONSTANTS = listOf("file", "filename", "fileext", "filenameext", "folder", "foldername", "template")
        private val KEYWORDS = listOf(
            "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "is", "null", "object",
            "return", "this", "true", "try", "catch", "finally", "throw", "val", "var", "when", "while",
        )
    }
}

/** One proposal: [label] in the list, [insert] replaces the typed word, then the caret goes [caretBack] characters back. */
data class Completion(val label: String, val insert: String, val caretBack: Int = 0) {
    /** The name the typed word is compared with. */
    val name: String get() = insert.substringBefore('(')
}

