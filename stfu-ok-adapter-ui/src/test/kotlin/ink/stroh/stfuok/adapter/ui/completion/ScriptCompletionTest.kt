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

    /** DEC Q233: in a template text field only inside a <<< ... >>> block. */
    @Test
    fun aTextFieldCompletesOnlyInsideACodeBlock() {
        fun inBlock(text: String) = ScriptCompletion.inCodeBlock(text.replace("|", ""), text.indexOf('|'))

        assertEquals(listOf(false, true, false, true), listOf(inBlock("Folge fi|"), inBlock("Folge <<< fi|"), inBlock("<<< a >>> fi|"), inBlock("<<< a >>> <<< fi|")))
    }

    /** Accepting replaces the typed word; a function gets "()" with the caret between them. */
    @Test
    fun acceptingReplacesTheTypedWord() {
        val function = completion.candidates("x = Rea", 7, emptyList()).first { it.label == "ReadFile(path)" }
        val constant = completion.candidates("x = filen", 9, emptyList()).first { it.label == "filename" }

        assertEquals("x = ReadFile() + 1" to 13, completion.accept("x = Rea + 1", 7, function))
        assertEquals("x = filename" to 12, completion.accept("x = filen", 9, constant))
    }
}
