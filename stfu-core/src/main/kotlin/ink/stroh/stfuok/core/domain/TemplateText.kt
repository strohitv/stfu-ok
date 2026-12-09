package ink.stroh.stfuok.core.domain

/**
 * The template language (ADD 1, DEC QL1, analysis/06 1.2): `<name>` placeholders and `<<< code >>>` blocks.
 * [field] gives the value of a placeholder name, [block] runs the code of a block and gives its text.
 */
object TemplateText {
    fun evaluate(text: String, field: (String) -> String, block: (String) -> String): String {
        val result = StringBuilder()
        var pos = 0
        while (pos < text.length) {
            val start = text.indexOf('<', pos)
            if (start < 0) break
            result.append(text, pos, start)
            val blockEnd = if (text.startsWith(BLOCK_OPEN, start) && start + BLOCK_OPEN.length < text.length) {
                text.indexOf(BLOCK_CLOSE, start + BLOCK_OPEN.length).takeIf { it >= 0 }
            } else {
                null
            }
            val fieldEnd = if (blockEnd == null) matchingClose(text, start) else null
            when {
                blockEnd != null -> {
                    result.append(block(text.substring(start + BLOCK_OPEN.length, blockEnd)))
                    pos = blockEnd + BLOCK_CLOSE.length
                }
                fieldEnd != null -> {
                    result.append(field(text.substring(start + 1, fieldEnd).trim().lowercase()))
                    pos = fieldEnd + 1
                }
                else -> { // unclosed: stays as text, the scan goes on after it
                    result.append('<')
                    pos = start + 1
                }
            }
        }
        return result.append(text, pos, text.length).filterNot { it == '<' || it == '>' }.toString()
    }

    private const val BLOCK_OPEN = "<<<"
    private const val BLOCK_CLOSE = ">>>"

    /** The index of the `>` that closes the `<` at [open], counting nested pairs; null if it stays open. */
    private fun matchingClose(text: String, open: Int): Int? {
        var depth = 0
        for (i in open until text.length) {
            when (text[i]) {
                '<' -> depth++
                '>' -> if (--depth == 0) return i
            }
        }
        return null
    }
}
