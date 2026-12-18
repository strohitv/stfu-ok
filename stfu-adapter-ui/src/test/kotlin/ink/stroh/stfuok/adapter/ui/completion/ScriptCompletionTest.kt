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

    private fun labels(text: String, fields: List<String> = emptyList()) =
        completion.candidates(text.replace("|", ""), text.indexOf('|'), fields).map { it.label }

    /**
     * Built-ins (with parameters), constants and the template's fields first, then Kotlin keywords and the names of the
     * same text, each alphabetical, filtered by the prefix ignoring case, without duplicates or the prefix itself.
     */
    @Test
    fun theCandidatesStartWithTheScriptApi() {
        assertEquals(
            listOf("file", "fileext", "filename", "filenameext", "FindNumber(input, numberToFind)", "findNumber(input, numberToFind)", "folder", "foldername"),
            labels("val a = f|").take(8),
        )
        assertEquals(listOf("false", "fertig", "finally", "finde", "for", "fun"), labels("val finde = 1\nfertig\nf|").drop(8))
        assertEquals(listOf("spielname", "staffel"), labels("s|", listOf("staffel", "spielname")).filter { it in setOf("spielname", "staffel") })
        assertEquals(emptyList(), labels("name.|"))
        assertEquals(listOf("val", "var"), labels("va|"))
    }
}
