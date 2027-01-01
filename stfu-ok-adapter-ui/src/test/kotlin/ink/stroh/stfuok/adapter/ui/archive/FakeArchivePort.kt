package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.AddToArchive
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.ArchiveQuery
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.DeleteArchiveEntry
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.MoveBackToQueue
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Instant

/** An archive in memory that records the calls and refuses the entries in [refusals]. */
class FakeArchivePort(private val inCore: () -> Boolean = { true }) : ArchivePort {
    val entries = mutableListOf<ArchiveEntryView>()
    val calls = mutableListOf<String>()
    val refusals = mutableMapOf<ArchiveEntryId, UseCaseError>()
    var addRefusal: UseCaseError? = null

    fun put(id: Long, account: String = "UC1", title: String? = null) {
        entries += ArchiveEntryView(ArchiveEntryId(id), AccountId(account), "/videos/$id.mp4", null, Instant.parse("2026-03-01T17:05:00Z"), title)
    }

    override fun list(caller: CallerContext, query: ArchiveQuery): UseCaseResult<Page<ArchiveEntryView>> {
        called("list ${query.accountId?.value} ${query.page.offset} ${query.page.limit}")
        val matching = entries.filter { query.accountId == null || it.accountId == query.accountId }
        return UseCaseResult.Success(Page(matching.drop(query.page.offset).take(query.page.limit), matching.size))
    }

    override fun add(caller: CallerContext, command: AddToArchive): UseCaseResult<List<ArchiveEntryView>> {
        called("add ${command.accountId.value} ${command.videoFiles}")
        return addRefusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(emptyList())
    }

    override fun moveBack(caller: CallerContext, command: MoveBackToQueue): UseCaseResult<QueueEntryView> {
        called("moveBack ${command.entryId.value}")
        val entry = take(command.entryId) ?: return UseCaseResult.Failure(refusal(command.entryId))
        return UseCaseResult.Success(QueueEntryView(QueueEntryId(1), 1, entry.accountId, null, entry.videoFile, JobState.NOT_STARTED, false, VideoDetails()))
    }

    override fun delete(caller: CallerContext, command: DeleteArchiveEntry): UseCaseResult<Unit> {
        called("delete ${command.entryId.value}")
        take(command.entryId) ?: return UseCaseResult.Failure(refusal(command.entryId))
        return UseCaseResult.Success(Unit)
    }

    private fun take(id: ArchiveEntryId): ArchiveEntryView? =
        if (id in refusals) null else entries.firstOrNull { it.id == id }?.also { entries -= it }

    private fun refusal(id: ArchiveEntryId) = refusals[id] ?: UseCaseError(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, listOf("${id.value}"))

    private fun called(call: String) {
        check(inCore()) { "$call outside the core executor" }
        calls += call
    }
}

/** The archive tab's controller on fakes, for tests that load views containing it. */
fun fakeArchiveController(messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages, now: java.util.concurrent.Executor) = ArchiveController(
    ArchiveListModel(
        ink.stroh.stfuok.adapter.ui.account.FakeAccountPort(), FakeArchivePort(), ink.stroh.stfuok.adapter.ui.queue.FakeEventPort(), messages,
        ArchiveRows(java.time.ZoneOffset.UTC), now, now,
    ),
)
