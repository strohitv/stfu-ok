package ink.stroh.stfuok.adapter.ui.update

import kotlin.test.Test
import kotlin.test.assertEquals

/** AC7 P5: what the Markdown of the release notes becomes (text lines, style classes, links); no JavaFX. */
class MarkdownNotesTest {
    private fun lines(markdown: String): List<String> = MarkdownNotes.convert(markdown).lines.map { line -> line.runs.joinToString("") { it.text } }

    /** The style classes of the run with [text]. */
    private fun classes(markdown: String, text: String): Set<String> =
        MarkdownNotes.convert(markdown).lines.flatMap { it.runs }.single { it.text == text }.classes

    /** AC7 test 8. */
    @Test
    fun headingsGetTheirLevelsClassWithAnEmptyLineBetweenBlocks() {
        val markdown = "# Eins\n## Zwei\n### Drei\n#### Vier\n###### Sechs"

        assertEquals(listOf("Eins", "", "Zwei", "", "Drei", "", "Vier", "", "Sechs"), lines(markdown))
        assertEquals(
            listOf(setOf("h1"), setOf("h2"), setOf("h3"), setOf("h3"), setOf("h3")),
            listOf("Eins", "Zwei", "Drei", "Vier", "Sechs").map { classes(markdown, it) },
        )
    }

    /** AC7 test 9. */
    @Test
    fun aSoftLineBreakIsASpaceAndAHardOneALineBreak() {
        assertEquals(listOf("Eine Zeile weiter", "neue Zeile", "", "Zweiter Absatz"), lines("Eine Zeile\nweiter  \nneue Zeile\n\nZweiter Absatz"))
    }

    /** AC7 test 10. */
    @Test
    fun boldItalicAndInlineCodeGetTheirClassesAndNestedOnesBoth() {
        val markdown = "**fett** *schräg* `code` **fett *beides***"

        assertEquals(listOf("fett schräg code fett beides"), lines(markdown))
        assertEquals(
            listOf(setOf("strong"), setOf("em"), setOf("code"), setOf("strong", "em")),
            listOf("fett", "schräg", "code", "beides").map { classes(markdown, it) },
        )
    }

    /** AC7 test 11. */
    @Test
    fun listsGetTheirMarkersAndANestedListIsIndentedOneLevel() {
        val notes = MarkdownNotes.convert("- a\n- b\n  - c\n\n3. x\n4. y")

        assertEquals(listOf("• a", "• b", "• c", "", "3. x", "4. y"), notes.lines.map { line -> line.runs.joinToString("") { it.text } })
        assertEquals(listOf(0, 0, 1, 0, 0, 0), notes.lines.map { it.indent })
    }

    /** AC7 test 12. */
    @Test
    fun aCodeBlockKeepsItsLinesAndABlockQuoteIsIndented() {
        val markdown = "```\nval a = 1\n  val b\n```\n\n> Zitat"
        val notes = MarkdownNotes.convert(markdown)

        assertEquals(listOf("val a = 1", "  val b", "", "Zitat"), lines(markdown))
        assertEquals(listOf(setOf("code-block"), setOf("code-block"), setOf("quote")), listOf("val a = 1", "  val b", "Zitat").map { classes(markdown, it) })
        assertEquals(listOf(0, 0, 0, 1), notes.lines.map { it.indent })
    }

    /** AC7 test 13: one more empty line than between other blocks. */
    @Test
    fun aThematicBreakIsAnEmptyLine() {
        assertEquals(listOf("a", "", "", "b"), lines("a\n\n---\n\nb"))
    }

    /** AC7 test 14. */
    @Test
    fun webAndMailLinksAreLinksAndOthersPlainText() {
        val notes = MarkdownNotes.convert("[Web](https://example.org/a) [alt](http://example.org) [Mail](mailto:a@example.org) [lokal](docs/x.md)")

        assertEquals(
            listOf(
                NoteRun("Web", setOf("link"), "https://example.org/a"), NoteRun(" "), NoteRun("alt", setOf("link"), "http://example.org"),
                NoteRun(" "), NoteRun("Mail", setOf("link"), "mailto:a@example.org"), NoteRun(" lokal"),
            ),
            notes.lines.single().runs,
        )
    }

    /** AC7 test 15. */
    @Test
    fun anImageGivesItsAltTextHtmlIsLeftOutAndATableStaysPlainText() {
        val markdown = "Bild: ![Fenster](bild.png) <b>fett</b>\n\n<div>weg</div>\n\n| A | B |\n|---|---|\n| 1 | 2 |"

        assertEquals(listOf("Bild: Fenster fett", "", "| A | B |", "|---|---|", "| 1 | 2 |"), lines(markdown))
    }
}
