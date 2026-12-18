package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.Instant

/** Inbound port for the template recycle bin (owner request, DEC Q168, Q175-Q180, Q237, Q238). */
interface TemplateBinPort {
    /** The account's templates in the bin, the newest removal first. */
    @RequiresPermission(Permission.READ)
    fun binned(caller: CallerContext, accountId: AccountId): UseCaseResult<List<BinnedTemplate>>

    /** "Wiederherstellen": back in use at its kept place (DEC Q175, Q179); only a template in the bin. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun restore(caller: CallerContext, id: TemplateId): UseCaseResult<Unit>

    /**
     * "Endgültig löschen" (DEC Q175): its paths switch to the empty default template, queue and archive entries lose
     * the reference, then the template is gone; only a template in the bin.
     */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun deleteForever(caller: CallerContext, id: TemplateId): UseCaseResult<Unit>

    /** "Papierkorb leeren" (DEC Q238): every binned template of the account, deleted for good; gives their number. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun emptyBin(caller: CallerContext, accountId: AccountId): UseCaseResult<Int>
}

/** A template in the bin with the time it was removed. */
data class BinnedTemplate(val id: TemplateId, val name: String, val removedAt: Instant)
