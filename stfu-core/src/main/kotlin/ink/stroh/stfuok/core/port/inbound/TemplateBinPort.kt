package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.Instant

/** Inbound port for the template recycle bin (owner request, DEC Q168, Q175-Q180, Q237, Q238). */
interface TemplateBinPort {
    /** The account's templates in the bin, the newest removal first. */
    @RequiresPermission(Permission.READ)
    fun binned(caller: CallerContext, accountId: AccountId): UseCaseResult<List<BinnedTemplate>>
}

/** A template in the bin with the time it was removed. */
data class BinnedTemplate(val id: TemplateId, val name: String, val removedAt: Instant)
