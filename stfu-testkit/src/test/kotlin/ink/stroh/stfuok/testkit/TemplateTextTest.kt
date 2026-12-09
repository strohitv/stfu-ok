package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.TemplateText
import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateTextTest {

    private val fields = mutableMapOf<String, String>()
    private val blocks = mutableListOf<String>()

    private fun evaluate(text: String) =
        TemplateText.evaluate(text, { fields[it] ?: "" }, { code -> blocks += code; "[$code]" })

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
}
