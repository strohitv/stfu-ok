package ink.stroh.stfuok.core.domain

/**
 * The Updater's stored settings (SC14 (a), DEC Q61, Q65): release notes at every start as in the old app (default
 * on), pre-releases only on opt-in, and the version of the last start (to show the notes once after an update).
 */
data class UpdaterSettings(
    val showReleaseNotes: Boolean = true,
    val includePreReleases: Boolean = false,
    val lastStartedVersion: String? = null,
)
