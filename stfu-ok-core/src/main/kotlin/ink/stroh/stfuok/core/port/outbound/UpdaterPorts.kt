package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.ReleaseNotes

/**
 * Outbound ports of the Updater (ADD 10, DEC Q10, Q61, Q64). The adapters talk to GitHub Releases, download,
 * verify SHA-256 and the detached signature with the built-in public key, and start the per-OS installer.
 */
interface ReleaseSource {
    fun releases(): ReleaseListing

    /** The release notes at [location] (DEC J2), or null when they cannot be fetched. */
    fun notes(location: String): String?
}

sealed interface ReleaseListing {
    data class Listed(val releases: List<Release>) : ReleaseListing

    data class Failed(val reason: String) : ReleaseListing
}

/** One published release as the source lists it; [tag] is parsed by the core. */
data class Release(
    val tag: String,
    val draft: Boolean,
    val preRelease: Boolean,
    /** Where the release notes are, per language tag ("de"), if published; fetched only for the offer (DEC J2). */
    val notes: Map<String, ReleaseNotesLocation>,
    val target: ReleaseTarget,
)

/** Where one language's release notes are: [download] for the text, [page] for a browser (DEC Q397), if known. */
data class ReleaseNotesLocation(val download: String, val page: String?)

/** What this platform can do with a release (DEC Q10): install it, or only point to it (Linux). */
sealed interface ReleaseTarget {
    data class Installable(val download: String, val checksum: String, val signature: String) : ReleaseTarget

    data class NotifyOnly(val link: String) : ReleaseTarget
}

/** Works on its own thread and reports on the core executor (DEC J1), so the core thread never waits for it. */
interface UpdateDownloader {
    /** Downloads [location]; [done] gets the result once, on the core executor. */
    fun download(location: String, done: (DownloadResult) -> Unit)

    /** Removes a downloaded file, for example after a failed verification. */
    fun discard(file: String)
}

sealed interface DownloadResult {
    data class Downloaded(val file: String) : DownloadResult

    data class Failed(val reason: String) : DownloadResult
}

interface UpdateVerifier {
    /** Checks the SHA-256 checksum and the detached signature of [file]; [done] gets the result once, on the core executor (DEC J1). */
    fun verify(file: String, checksum: String, signature: String, done: (UpdateStepResult) -> Unit)
}

interface UpdateInstaller {
    /** Hands [file] to the installer or helper; on success the app must exit so that it can replace it. */
    fun install(file: String): UpdateStepResult
}

sealed interface UpdateStepResult {
    data object Done : UpdateStepResult

    data class Failed(val reason: String) : UpdateStepResult
}

/** The release notes of the installed version in the UI language (DEC Q19), if there are any. */
fun interface InstalledReleaseNotes {
    fun releaseNotes(): ReleaseNotes?
}
