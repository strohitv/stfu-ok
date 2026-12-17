package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId
import java.time.Instant

/** Inbound port for the directories watched by the AutoUploader. */
interface WatchPathPort {
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun add(caller: CallerContext, command: AddWatchPath): UseCaseResult<WatchPathView>

    /** Changes every setting of a directory (DEC Q155); no version, the last change wins. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun update(caller: CallerContext, command: UpdateWatchPath): UseCaseResult<WatchPathView>

    /** Stops watching a directory (DEC Q155); queued videos keep their template and move target (DEC T8). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun remove(caller: CallerContext, id: WatchPathId): UseCaseResult<Unit>

    /** "x": stops watching every directory of the account (DEC Q155); gives their number. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun removeAll(caller: CallerContext, accountId: AccountId): UseCaseResult<Int>

    /** "↑" / "↓": exchanges places with the neighbour of the same account (DEC Q157). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun move(caller: CallerContext, command: MoveWatchPath): UseCaseResult<Unit>

    @RequiresPermission(Permission.READ)
    fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<WatchPathView>>
}

data class AddWatchPath(
    val accountId: AccountId,
    val directory: String,
    val templateId: TemplateId,
)

data class UpdateWatchPath(
    val id: WatchPathId,
    val directory: String,
    val templateId: TemplateId,
    val filterPatterns: String = "*.mp4;*.mkv",
    val recursive: Boolean = false,
    val includeHidden: Boolean = false,
    val inactive: Boolean = false,
    val searchOrder: SearchOrder = SearchOrder.NAME_ASCENDING,
    val moveAfterUpload: Boolean = false,
    val moveTarget: String? = null,
)

data class MoveWatchPath(val id: WatchPathId, val direction: MoveDirection)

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
    val moveTarget: String? = null,
    /** The file the AutoUploader most recently queued from this directory, and when (DEC Q159). */
    val lastDetectedFile: String? = null,
    val lastDetectedAt: Instant? = null,
)
