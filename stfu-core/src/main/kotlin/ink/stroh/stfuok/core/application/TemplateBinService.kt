package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.BinnedTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.TemplateBinPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.TransactionPort
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

/** The template recycle bin (owner request, DEC Q168, Q175-Q180): list, restore and delete for good. */
class TemplateBinService(
    private val templates: TemplateRepository,
    private val watchPaths: WatchPathRepository,
    private val queue: QueueRepository,
    private val archive: ArchiveRepository,
    private val events: EventPublisher,
    private val transactions: TransactionPort,
) : TemplateBinPort {
    override fun binned(caller: CallerContext, accountId: AccountId): UseCaseResult<List<BinnedTemplate>> =
        UseCaseResult.Success(
            templates.findByAccount(accountId).mapNotNull { template -> template.removedAt?.let { BinnedTemplate(template.id, template.name, it) } }
                .sortedByDescending { it.removedAt },
        )

    override fun restore(caller: CallerContext, id: TemplateId): UseCaseResult<Unit> {
        val template = binnedTemplate(id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)
        templates.saveRemovedAt(id, null)
        announce(EventType.TEMPLATE_ADDED, template)
        return UseCaseResult.Success(Unit)
    }

    override fun deleteForever(caller: CallerContext, id: TemplateId): UseCaseResult<Unit> {
        val template = binnedTemplate(id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)
        val (paths, jobs) = transactions.inTransaction {
            val paths = watchPaths.findByAccount(template.accountId).filter { it.templateId == id }
                .mapNotNull { watchPaths.update(it.copy(templateId = Template.EMPTY_ID)) }
            val jobs = queue.query(QueueFilter(accountId = template.accountId), PageRequest(0, Int.MAX_VALUE)).items
                .filter { it.templateId == id }.mapNotNull { queue.update(it.copy(templateId = null)) }
            archive.forgetTemplate(id)
            templates.delete(id)
            paths to jobs
        }
        paths.forEach { events.publish(EventType.WATCH_PATH_CHANGED, "watchPath:${it.id.value}", it.accountId, mapOf("directory" to it.directory)) }
        jobs.forEach { events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, it) }
        announce(EventType.TEMPLATE_DELETED, template)
        return UseCaseResult.Success(Unit)
    }

    override fun emptyBin(caller: CallerContext, accountId: AccountId): UseCaseResult<Int> {
        val binned = templates.findByAccount(accountId).filter { it.removedAt != null }
        binned.forEach { deleteForever(caller, it.id) }
        return UseCaseResult.Success(binned.size)
    }

    private fun binnedTemplate(id: TemplateId): Template? = templates.find(id)?.takeIf { it.removedAt != null }

    private fun announce(type: EventType, template: Template) =
        events.publish(type, "template:${template.id.value}", template.accountId, mapOf("name" to template.name))
}
