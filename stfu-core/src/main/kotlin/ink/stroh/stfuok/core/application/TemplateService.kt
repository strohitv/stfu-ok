package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CreateTemplate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveTemplate
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UpdateTemplateScripts
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository
import java.time.Clock
import java.time.LocalDateTime

/** The template use cases (DEC Q160, Q167-Q180). */
class TemplateService(
    private val templates: TemplateRepository,
    private val settings: TemplateSettingsRepository,
    private val events: EventPublisher,
    private val clock: Clock,
) : TemplatePort {
    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<TemplateSummary>> =
        UseCaseResult.Success(templates.findByAccount(accountId).filter { it.removedAt == null }.map { TemplateSummary(it.id, it.name) })

    override fun template(caller: CallerContext, id: TemplateId): UseCaseResult<Template> =
        templates.find(id)?.let { UseCaseResult.Success(it) } ?: failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)

    override fun create(caller: CallerContext, command: CreateTemplate): UseCaseResult<Template> {
        val created = templates.add(
            Template(Template.EMPTY_ID, command.accountId, name = command.name, madeForKids = settings.load().madeForKidsDefault),
        )
        announce(EventType.TEMPLATE_ADDED, created)
        return UseCaseResult.Success(created)
    }

    override fun update(caller: CallerContext, template: Template): UseCaseResult<Template> {
        val stored = active(template.id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, template.id.value)
        val malformed = template.malformedFields()
        if (malformed.isNotEmpty()) return failure(ErrorCode.INVALID_TEMPLATE, *malformed.toTypedArray())
        val changed = template.copy(
            accountId = stored.accountId,
            preparationScript = stored.preparationScript,
            cleanupScript = stored.cleanupScript,
            extraJars = stored.extraJars,
            legacyCSharp = stored.legacyCSharp,
            nextUploadSuggestion = stored.nextUploadSuggestion,
            removedAt = stored.removedAt,
        )
        val updated = templates.update(changed) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, template.id.value)
        announce(EventType.TEMPLATE_CHANGED, updated)
        return UseCaseResult.Success(updated)
    }

    override fun setNextUploadSuggestion(caller: CallerContext, id: TemplateId, suggestion: LocalDateTime?): UseCaseResult<Template> {
        val stored = active(id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)
        val updated = templates.update(stored.copy(nextUploadSuggestion = suggestion)) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)
        announce(EventType.TEMPLATE_CHANGED, updated)
        return UseCaseResult.Success(updated)
    }

    override fun updateScripts(caller: CallerContext, command: UpdateTemplateScripts): UseCaseResult<Template> {
        val stored = active(command.id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, command.id.value)
        val changed = stored.copy(
            preparationScript = command.preparationScript,
            cleanupScript = command.cleanupScript,
            extraJars = command.extraJars,
            legacyCSharp = command.legacyCSharp,
        )
        val updated = templates.update(changed) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, command.id.value)
        announce(EventType.TEMPLATE_CHANGED, updated)
        return UseCaseResult.Success(updated)
    }

    override fun duplicate(caller: CallerContext, id: TemplateId): UseCaseResult<Template> {
        val stored = active(id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)
        val copy = templates.add(stored.copy(id = Template.EMPTY_ID, name = "${stored.name} (Kopie)", nextUploadSuggestion = null))
        announce(EventType.TEMPLATE_ADDED, copy)
        return UseCaseResult.Success(copy)
    }

    override fun move(caller: CallerContext, command: MoveTemplate): UseCaseResult<Unit> {
        val moved = active(command.id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, command.id.value)
        val order = templates.findByAccount(moved.accountId).filter { it.removedAt == null }
        val up = command.direction == MoveDirection.UP
        val neighbour = order.getOrNull(order.indexOfFirst { it.id == moved.id } + if (up) -1 else 1)
            ?: return failure(if (up) ErrorCode.TEMPLATE_AT_START else ErrorCode.TEMPLATE_AT_END)
        templates.swapOrder(moved.id, neighbour.id)
        announce(EventType.TEMPLATE_CHANGED, moved)
        announce(EventType.TEMPLATE_CHANGED, neighbour)
        return UseCaseResult.Success(Unit)
    }

    override fun remove(caller: CallerContext, id: TemplateId): UseCaseResult<Unit> {
        val removed = active(id) ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)
        toBin(removed)
        return UseCaseResult.Success(Unit)
    }

    override fun removeAll(caller: CallerContext, accountId: AccountId): UseCaseResult<Int> {
        val inUse = templates.findByAccount(accountId).filter { it.removedAt == null }
        inUse.forEach(::toBin)
        return UseCaseResult.Success(inUse.size)
    }

    /** DEC Q168, Q179: marked with the time; the position stays for a restore. */
    private fun toBin(template: Template) {
        templates.saveRemovedAt(template.id, clock.instant())
        announce(EventType.TEMPLATE_REMOVED, template)
    }

    /** A stored template that is not in the recycle bin (DEC Q178), or null. */
    private fun active(id: TemplateId): Template? = templates.find(id)?.takeIf { it.removedAt == null }

    private fun announce(type: EventType, template: Template) =
        events.publish(type, "template:${template.id.value}", template.accountId, mapOf("name" to template.name))
}
