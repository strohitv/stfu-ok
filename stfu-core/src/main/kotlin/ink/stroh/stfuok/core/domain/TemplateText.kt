package ink.stroh.stfuok.core.domain

/**
 * The template language (ADD 1, DEC QL1, analysis/06 1.2): `<name>` placeholders and `<<< code >>>` blocks.
 * [field] gives the value of a placeholder name, [block] runs the code of a block and gives its text.
 */
object TemplateText {
    fun evaluate(text: String, field: (String) -> String, block: (String) -> String): String = text
}
