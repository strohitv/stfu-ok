package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.TemplateText
import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateTextTest {

    private val fields = mutableMapOf<String, String>()
    private val blocks = mutableListOf<String>()

    private fun evaluate(text: String) =
        TemplateText.evaluate(text, { fields[it] ?: "" }, { code -> blocks += code; "R${blocks.size}" })

    @Test
    fun textWithoutPlaceholdersStaysAsItIs() {
        assertEquals("Folge 12 - Let's Play", evaluate("Folge 12 - Let's Play"))
    }

    /** analysis/06 1.2: the name is trimmed and lowercased; an unknown name gives "". */
    @Test
    fun aPlaceholderIsReplacedByItsFieldAndAnUnknownOneByNothing() {
        fields["episode"] = "12"

        assertEquals("Folge 12 von ", evaluate("Folge < Episode > von <season>"))
    }

    /** analysis/06 1.2: nested pairs are counted, so the outer pair is one placeholder. */
    @Test
    fun nestedPairsFormOnePlaceholder() {
        fields["a<b>c"] = "x"

        assertEquals("1 x 2", evaluate("1 <a<b>c> 2"))
    }

    /** analysis/06 1.2: a block runs its code and ends at the first >>>, without nesting. */
    @Test
    fun aCodeBlockIsReplacedByItsResult() {
        assertEquals("Folge R1 und R2", evaluate("Folge <<<episode + 1>>> und <<<a >> b>>>"))
        assertEquals(listOf("episode + 1", "a >> b"), blocks)
    }

    /** analysis/06 1.2, 1.8: every remaining < and > is removed at the end (YouTube allows neither). */
    @Test
    fun theRemainingAngleBracketsAreRemoved() {
        fields["x"] = "a<b>c"

        assertEquals("abc 3  2", evaluate("<x> 3 > 2"))
    }

    /** analysis/06 1.2: an unclosed < or <<< stays as text (its brackets removed at the end); the scan goes on. */
    @Test
    fun anUnclosedPlaceholderOrBlockStaysAsText() {
        fields["x"] = "X"

        assertEquals(listOf("Teil 3 X", "a c X"), listOf(evaluate("Teil <3 <x>"), evaluate("a <<<c <x>")))
        assertEquals(emptyList(), blocks)
    }

    /** DEC Q39a: inserted text is not evaluated again, so code in a field value or a block result never runs. */
    @Test
    fun insertedTextIsNotEvaluatedAgain() {
        fields["x"] = "<<<danger()>>> <y>"
        fields["y"] = "Y"

        assertEquals("danger() y", evaluate("<x>"))
        assertEquals(emptyList(), blocks)
    }

    /** SC9 (a): constants are no placeholders; <file> looks for a planned-video field called "file". */
    @Test
    fun aConstantNameIsOnlyAFieldName() {
        assertEquals("Datei: ", evaluate("Datei: <file>"))
    }

    /** analysis/06 1.8: the old validity check looks only at the structure, it runs no code. */
    @Test
    fun textIsWellFormedWhenEveryPlaceholderAndBlockIsClosed() {
        val texts = listOf("", "a <b> <<<c >> d>>>", "a <b", "<<<c", "<a<b>", "x >")

        assertEquals(listOf(true, true, false, false, false, true), texts.map { TemplateText.isWellFormed(it) })
        assertEquals(emptyList(), blocks)
    }

    /** analysis/06 1.8: the template names its evaluated fields that are not well formed. */
    @Test
    fun aTemplateNamesItsMalformedFields() {
        val template = Template(TemplateId(1), TestAccounts.A.id, title = "<ok>", description = "<<<open", tags = "a, <b", thumbnailPath = "<x>")

        assertEquals(listOf("description", "tags"), template.malformedFields())
    }
}
