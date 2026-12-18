package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.TemplateBinService
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.BinnedTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** The template recycle bin (owner request, DEC Q168, Q175-Q180, Q237, Q238). */
class TemplateBinServiceTest {
    private val caller = CallerContext.LOCAL_DESKTOP
    private val accountA = TestAccounts.A.id
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val templates = InMemoryTemplateRepository()
    private val watchPaths = InMemoryWatchPathRepository()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val service = TemplateBinService(templates, watchPaths, queue, archive, events, FakeTransactions())

    private fun binned(name: String, account: ink.stroh.stfuok.core.domain.AccountId = accountA): Template {
        val added = templates.add(Template(TemplateId(0), account, name = name))
        templates.saveRemovedAt(added.id, clock.instant())
        clock.advance(Duration.ofMinutes(1))
        return templates.find(added.id)!!
    }

    /** The account's binned templates, newest removal first; templates in use and of other accounts are not listed. */
    @Test
    fun theBinListsTheRemovedTemplatesNewestFirst() {
        val older = binned("alt")
        val newer = binned("neu")
        binned("anderer", TestAccounts.B.id)
        templates.add(Template(TemplateId(0), accountA, name = "aktiv"))

        assertEquals(
            listOf(BinnedTemplate(newer.id, "neu", newer.removedAt!!), BinnedTemplate(older.id, "alt", older.removedAt!!)),
            service.binned(caller, accountA).orFail(),
        )
    }
}
