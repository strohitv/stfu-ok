package ink.stroh.stfuok.adapter.ui.completion

import kotlin.test.Test
import kotlin.test.assertEquals

/** Basic autocompletion for scripts and <<< ... >>> blocks (owner request, DEC X1, Q233-Q236). */
class ScriptCompletionTest {
    private val completion = ScriptCompletion()

    /** The letters, digits and "_" before the caret; nothing after ".", inside a string or a comment. */
    @Test
    fun thePrefixIsTheWordBeforeTheCaret() {
        fun prefix(text: String) = completion.prefixAt(text.replace("|", ""), text.indexOf('|'))

        assertEquals(
            listOf("Rea", "", "file_n", null, null, null, "x"),
            listOf(
                prefix("val a = Rea|"), prefix("val a = |"), prefix("file_n|"), prefix("name.len|"), prefix("val s = \"Rea|"),
                prefix("// Rea|"), prefix("\"a\" + x|"),
            ),
        )
    }
}
