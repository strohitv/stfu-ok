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
}
