package ink.stroh.stfuok.core.domain

import java.time.Instant

/** A file the AutoUploader queued from a directory, and when (DEC Q159). */
data class DetectedFile(val path: String, val at: Instant)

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
    /** Target directory of "move after upload" (old app: MoveDirectoryPath). */
    val moveTarget: String?,
    /** The file the AutoUploader most recently queued from this directory (DEC Q159); run-time state, not exported (Q165). */
    val lastDetected: DetectedFile? = null,
) {
    /** Like the old app: searching hidden directories means descending into them. */
    fun withIncludeHidden(on: Boolean) = copy(includeHidden = on, recursive = recursive || on)

    /** Like the old app: without recursion there is nothing hidden to descend into. */
    fun withRecursive(on: Boolean) = copy(recursive = on, includeHidden = includeHidden && on)

    companion object {
        /** Id of an entry that is not stored yet; the repository assigns the real one. */
        val UNSAVED_ID = WatchPathId(0)

        /** A new entry with the defaults of the old app (PathForm: filter "*.mp4;*.mkv", nothing else enabled). */
        fun newWithDefaults(accountId: AccountId, directory: String, templateId: TemplateId) = WatchPath(
            id = UNSAVED_ID,
            accountId = accountId,
            directory = directory,
            templateId = templateId,
            filterPatterns = "*.mp4;*.mkv",
            recursive = false,
            includeHidden = false,
            inactive = false,
            searchOrder = SearchOrder.NAME_ASCENDING,
            moveAfterUpload = false,
            moveTarget = null,
        )
    }
}
