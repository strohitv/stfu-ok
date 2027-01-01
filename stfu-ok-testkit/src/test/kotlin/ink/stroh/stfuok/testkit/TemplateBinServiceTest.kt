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

    private fun announced(): List<String> = received.map { "${it.type} ${it.entityId}" }
    private val received = mutableListOf<ink.stroh.stfuok.core.port.inbound.Event>().also { list -> events.subscribe(caller) { list += it } }

    /** DEC Q175, Q179: "Wiederherstellen" brings the template back at its kept place; templates not in the bin are refused. */
    @Test
    fun aRestoredTemplateIsInUseAgainAtItsPlace() {
        val first = templates.add(Template(TemplateId(0), accountA, name = "eins"))
        val restored = binned("zwei")
        templates.add(Template(TemplateId(0), accountA, name = "drei"))

        service.restore(caller, restored.id).orFail()

        assertEquals(listOf("eins", "zwei", "drei"), templates.findByAccount(accountA).filter { it.removedAt == null }.map { it.name })
        assertEquals(listOf("TEMPLATE_ADDED template:${restored.id.value}"), announced())
        assertEquals(
            ink.stroh.stfuok.core.port.inbound.UseCaseResult.Failure(
                ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.TEMPLATE_NOT_FOUND, listOf("${first.id.value}")),
            ),
            service.restore(caller, first.id),
        )
    }

    /**
     * DEC Q175: "Endgültig löschen" switches its paths to the empty default template, its queue and archive entries
     * lose the reference, and the template is gone; one event each. Only templates in the bin.
     */
    @Test
    fun aTemplateDeletedForGoodLeavesNoReference() {
        val gone = binned("weg")
        val kept = templates.add(Template(TemplateId(0), accountA, name = "bleibt"))
        val path = watchPaths.add(ink.stroh.stfuok.core.domain.WatchPath.newWithDefaults(accountA, "/videos/a", gone.id))
        val otherPath = watchPaths.add(ink.stroh.stfuok.core.domain.WatchPath.newWithDefaults(accountA, "/videos/b", kept.id))
        val job = queue.add(ink.stroh.stfuok.core.domain.QueueEntry(accountA, gone.id, "/videos/a/1.mp4"))
        val archived = archive.add(ink.stroh.stfuok.core.domain.ArchiveEntry(accountA, "/videos/a/0.mp4", gone.id, clock.instant()))

        service.deleteForever(caller, gone.id).orFail()

        assertEquals(null, templates.find(gone.id))
        assertEquals(listOf(Template.EMPTY_ID, kept.id), listOf(path, otherPath).map { watchPaths.find(it.id)?.templateId })
        assertEquals(listOf(null, null), listOf(queue.find(job.id)?.templateId, archive.find(archived.id)?.templateId))
        assertEquals(
            listOf("WATCH_PATH_CHANGED watchPath:${path.id.value}", "QUEUE_ENTRY_CHANGED queueEntry:${job.id.value}", "TEMPLATE_DELETED template:${gone.id.value}"),
            announced(),
        )
        assertEquals(
            ink.stroh.stfuok.core.port.inbound.UseCaseResult.Failure(
                ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.TEMPLATE_NOT_FOUND, listOf("${kept.id.value}")),
            ),
            service.deleteForever(caller, kept.id),
        )
    }

    /** DEC Q238: "Papierkorb leeren" deletes every binned template of the account for good; others stay. */
    @Test
    fun emptyingTheBinDeletesAllOfTheAccount() {
        binned("eins")
        binned("zwei")
        val otherAccount = binned("anderer", TestAccounts.B.id)
        val inUse = templates.add(Template(TemplateId(0), accountA, name = "aktiv"))

        val deleted = service.emptyBin(caller, accountA).orFail()

        assertEquals(2, deleted)
        assertEquals(listOf("aktiv"), templates.findByAccount(accountA).map { it.name })
        assertEquals(listOf(otherAccount.id, inUse.id).map { true }, listOf(otherAccount, inUse).map { templates.find(it.id) != null })
    }

    /** Reading needs READ, changing needs CHANGE_CONFIGURATION. */
    @Test
    fun aReaderMaySeeTheBinButNotChangeIt() {
        val port = ink.stroh.stfuok.core.application.PermissionEnforcement.protect(ink.stroh.stfuok.core.port.inbound.TemplateBinPort::class.java, service)
        val reader = CallerContext(ink.stroh.stfuok.core.port.inbound.CallerKind.WEB_CLIENT, setOf(ink.stroh.stfuok.core.port.inbound.Permission.READ))
        val gone = binned("weg")
        val denied = ink.stroh.stfuok.core.port.inbound.UseCaseResult.Failure(
            ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION")),
        )

        assertEquals(1, port.binned(reader, accountA).orFail().size)
        assertEquals(listOf(denied, denied, denied), listOf(port.restore(reader, gone.id), port.deleteForever(reader, gone.id), port.emptyBin(reader, accountA)))
    }
}
