package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import kotlin.test.Test
import kotlin.test.assertEquals

/** The fields of planned videos (analysis/06 1.4, DEC Q170): the simple placeholders of the evaluated template fields. */
class TemplatePlaceholdersTest {
    private val template = Template(
        TemplateId(1), TestAccounts.A.id, title = "Teil < Nummer > <<<code()>>>", description = "<ort> und <nummer>",
        tags = "<tag>, lp", thumbnailPath = "/t/<nummer>.png",
    )

    @Test
    fun theNamesAreTheSimplePlaceholdersInOrderTrimmedAndLowercaseWithoutCodeBlocks() {
        assertEquals(listOf("nummer", "ort", "tag"), template.placeholderNames())
    }

    /** analysis/06 1.4: a field used only in the description gets a multi-line editor. */
    @Test
    fun aNameUsedOnlyInTheDescriptionIsMarked() {
        assertEquals(listOf(false, true, false), template.placeholderNames().map(template::isOnlyInDescription))
    }
}
