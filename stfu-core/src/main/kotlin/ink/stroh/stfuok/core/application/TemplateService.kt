package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

class TemplateService(private val templates: TemplateRepository) : TemplatePort {
    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<TemplateSummary>> =
        UseCaseResult.Success(templates.findByAccount(accountId).map { TemplateSummary(it.id, it.name) })
}
