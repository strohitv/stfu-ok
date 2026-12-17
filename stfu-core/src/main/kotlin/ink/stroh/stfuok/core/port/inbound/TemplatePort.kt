package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId

/** Inbound port for templates; F4 needs only the list for choosing a template (DEC Q160), F5 extends it. */
interface TemplatePort {
    /** The account's stored templates in their order; the empty default template is not listed (DEC T4). */
    @RequiresPermission(Permission.READ)
    fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<TemplateSummary>>
}

data class TemplateSummary(val id: TemplateId, val name: String)
