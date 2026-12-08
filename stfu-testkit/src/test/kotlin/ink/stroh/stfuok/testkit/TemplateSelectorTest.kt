package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.TemplateSelector
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateSelectorTest {

    private val templateOfB = Template(TemplateId(2), TestAccounts.B.id, name = "Series", title = "<name>")
    private val selector = TemplateSelector(InMemoryTemplateRepository(templateOfB), PathRules.LINUX)

    /** spec/06: the entry belongs to the account that owns the selected template. */
    @Test
    fun aMatchingDirectoryGivesItsTemplateAndTheTemplatesAccount() {
        val directory = WatchPath.newWithDefaults(TestAccounts.B.id, "/videos", templateOfB.id)

        val selected = selector.select("/videos/clip.mp4", listOf(directory), fallbackAccount = TestAccounts.A.id)

        assertEquals(templateOfB, selected)
        assertEquals(TestAccounts.B.id, selected.accountId)
    }
}
