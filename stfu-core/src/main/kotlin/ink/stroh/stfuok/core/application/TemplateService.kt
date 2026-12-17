package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CreateTemplate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository
import java.time.Clock

/** The template use cases (DEC Q160, Q167-Q180). */
class TemplateService(
    private val templates: TemplateRepository,
    private val settings: TemplateSettingsRepository,
    private val events: EventPublisher,
    private val clock: Clock,
) : TemplatePort {
    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<TemplateSummary>> =
        UseCaseResult.Success(templates.findByAccount(accountId).map { TemplateSummary(it.id, it.name) })

    override fun template(caller: CallerContext, id: TemplateId): UseCaseResult<Template> =
        templates.find(id)?.let { UseCaseResult.Success(it) } ?: failure(ErrorCode.TEMPLATE_NOT_FOUND, id.value)

    override fun create(caller: CallerContext, command: CreateTemplate): UseCaseResult<Template> {
        val created = templates.add(
            Template(Template.EMPTY_ID, command.accountId, name = command.name, madeForKids = settings.load().madeForKidsDefault),
        )
        announce(EventType.TEMPLATE_ADDED, created)
        return UseCaseResult.Success(created)
    }

    private fun announce(type: EventType, template: Template) =
        events.publish(type, "template:${template.id.value}", template.accountId, mapOf("name" to template.name))
}
