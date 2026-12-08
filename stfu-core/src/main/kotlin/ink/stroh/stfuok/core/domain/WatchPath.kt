package ink.stroh.stfuok.core.domain

/** A directory watched by the AutoUploader (old app: Path). */
data class WatchPath(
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
