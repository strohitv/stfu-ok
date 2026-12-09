package ink.stroh.stfuok.core.domain

import java.time.LocalDateTime

/**
 * One run of the AutoUploader: the configured directories, and those the
 * user chose not to watch this time ("Pfad dieses mal nicht überwachen",
 * SC7 (1)).
 */
data class AutoUploaderRun(
    val directories: List<WatchPath>,
    val ignoredThisTime: Set<WatchPathId> = emptySet(),
    /** The start-times dialog's choices per directory (ADD 2, SC8, DEC Q42e). */
    val startOptions: Map<WatchPathId, StartOptions> = emptyMap(),
    /** For the directories the user did not set (SC8: the global values of the dialog). */
    val defaultStartOptions: StartOptions = StartOptions(),
) {
    fun startOptionsOf(directory: WatchPathId): StartOptions = startOptions[directory] ?: defaultStartOptions
}

/**
 * How a directory's videos get their publish times in one run (ADD 2): uploaded private without publish time,
 * from a custom start date instead of the template's suggestion, from a chosen start slot.
 */
data class StartOptions(val uploadPrivate: Boolean = false, val startDate: LocalDateTime? = null, val startIndex: Int? = null)

/** What a scan found and how many of those files it queued. */
data class ScanResult(val found: Int, val queued: Int)
