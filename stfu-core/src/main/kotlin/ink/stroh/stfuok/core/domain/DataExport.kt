package ink.stroh.stfuok.core.domain

import java.time.Instant

/**
 * Everything the JSON export holds (spec/11 "data safety", DEC Q79, Q80): every account with its templates, watch
 * paths, queue and archive entries, and the stored settings. Never tokens, passwords or resume data: the queue
 * entries come without [QueueEntry.resumeData]. Not the playlist, category or language caches.
 */
data class DataExport(
    val formatVersion: Int,
    val exportedAt: Instant,
    val appVersion: String,
    val accounts: List<AccountData>,
    val settings: SettingsData,
) {
    companion object {
        /** Raised when the meaning of the file changes, so an import can tell the versions apart. */
        const val FORMAT_VERSION = 1
    }
}

/** The data of one account. */
data class AccountData(
    val account: Account,
    val templates: List<Template>,
    val watchPaths: List<WatchPath>,
    val queueEntries: List<QueueEntry>,
    val archiveEntries: List<ArchiveEntry>,
)

/** The settings groups of the installation (DEC Q77). */
data class SettingsData(
    val autoUploader: AutoUploaderSettings,
    val updater: UpdaterSettings,
    val playlistService: PlaylistServiceSettings,
    /** DEC I2: the command line and script configuration of the end actions. */
    val endAction: EndActionSettings,
    /** DEC P3: the "made for kids" value of new templates. */
    val templates: TemplateSettings,
    /** DEC X3, Q242: the chosen language. */
    val ui: UiSettings = UiSettings(),
)
