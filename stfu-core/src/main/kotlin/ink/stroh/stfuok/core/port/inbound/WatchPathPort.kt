package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId

/** Inbound port for the directories watched by the AutoUploader. */
interface WatchPathPort {
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun add(caller: CallerContext, command: AddWatchPath): UseCaseResult<WatchPathView>

    @RequiresPermission(Permission.READ)
    fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<WatchPathView>>
}

data class AddWatchPath(
    val accountId: AccountId,
    val directory: String,
    val templateId: TemplateId,
)

data class WatchPathView(
    val id: WatchPathId,
    val accountId: AccountId,
    val directory: String,
    val templateId: TemplateId,
    val filterPatterns: String,
    val recursive: Boolean,
    val includeHidden: Boolean,
    val inactive: Boolean,
    val searchOrder: SearchOrder,
    val moveAfterUpload: Boolean,
)
