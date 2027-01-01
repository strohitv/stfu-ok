package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.Instant

/** Inbound port for the archive: the videos that must not be uploaded (again). */
interface ArchivePort {
    @RequiresPermission(Permission.READ)
    fun list(caller: CallerContext, query: ArchiveQuery): UseCaseResult<Page<ArchiveEntryView>>

    /** "Video hinzufügen" in the old app: files that must not be uploaded (DEC Q23, Q24a, Q24b). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun add(caller: CallerContext, command: AddToArchive): UseCaseResult<List<ArchiveEntryView>>

    /** "In Warteschlange verschieben" in the old app: queued again from the start, for the entry's own account (DEC Q22h). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun moveBack(caller: CallerContext, command: MoveBackToQueue): UseCaseResult<QueueEntryView>

    /** "Aus Archiv löschen" in the old app. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun delete(caller: CallerContext, command: DeleteArchiveEntry): UseCaseResult<Unit>
}

data class DeleteArchiveEntry(val entryId: ArchiveEntryId)

data class MoveBackToQueue(val entryId: ArchiveEntryId)

/** Adds [videoFiles] for [accountId], without a template; paths already in the archive are skipped. */
data class AddToArchive(val accountId: AccountId, val videoFiles: List<String>)

/** The entries of [accountId] (all if null), one page in archive order. */
data class ArchiveQuery(val accountId: AccountId? = null, val page: PageRequest = PageRequest(0, 50))

/** An archive entry as other adapters see it. */
data class ArchiveEntryView(
    val id: ArchiveEntryId,
    val accountId: AccountId,
    val videoFile: String,
    val templateId: TemplateId?,
    val archivedAt: Instant,
    /** The uploaded video's title, or null (DEC Q199). */
    val title: String? = null,
)
