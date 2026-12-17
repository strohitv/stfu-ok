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

    /** DEC QL13: the empty default template; it has no owner, so it takes the caller's fallback account (DEC Q28c). */
    @Test
    fun noMatchingDirectoryGivesTheEmptyTemplateForTheFallbackAccount() {
        val directory = WatchPath.newWithDefaults(TestAccounts.B.id, "/videos", templateOfB.id)

        val selected = selector.select("/elsewhere/clip.mp4", listOf(directory), fallbackAccount = TestAccounts.A.id)

        assertEquals(Template.empty(TestAccounts.A.id), selected)
    }

    /** DEC Q28d: a directory whose template no longer exists behaves like no match. */
    @Test
    fun aMatchWhoseTemplateIsGoneGivesTheEmptyTemplate() {
        val directory = WatchPath.newWithDefaults(TestAccounts.B.id, "/videos", TemplateId(99))

        val selected = selector.select("/videos/clip.mp4", listOf(directory), fallbackAccount = TestAccounts.A.id)

        assertEquals(Template.empty(TestAccounts.A.id), selected)
    }

    /** DEC Q176: a template in the recycle bin is not used; the directory gives the empty template until it is restored. */
    @Test
    fun aMatchWhoseTemplateIsInTheRecycleBinGivesTheEmptyTemplate() {
        val binned = Template(TemplateId(3), TestAccounts.B.id, name = "weg", removedAt = java.time.Instant.EPOCH)
        val directory = WatchPath.newWithDefaults(TestAccounts.B.id, "/videos", binned.id)

        val selected = TemplateSelector(InMemoryTemplateRepository(binned), PathRules.LINUX)
            .select("/videos/clip.mp4", listOf(directory), fallbackAccount = TestAccounts.A.id)

        assertEquals(Template.empty(TestAccounts.A.id), selected)
    }
}
