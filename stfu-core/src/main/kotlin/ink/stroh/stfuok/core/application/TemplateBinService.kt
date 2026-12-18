package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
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

    private fun binnedTemplate(id: TemplateId): Template? = templates.find(id)?.takeIf { it.removedAt != null }

    private fun announce(type: EventType, template: Template) =
        events.publish(type, "template:${template.id.value}", template.accountId, mapOf("name" to template.name))
}
