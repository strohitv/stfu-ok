package ink.stroh.stfuok.core.domain

/**
 * One run of the AutoUploader: the configured directories, and those the
 * user chose not to watch this time ("Pfad dieses mal nicht überwachen",
 * SC7 (1)).
 */
data class AutoUploaderRun(val directories: List<WatchPath>, val ignoredThisTime: Set<WatchPathId> = emptySet())

/** What a scan found and how many of those files it queued. */
data class ScanResult(val found: Int, val queued: Int)
