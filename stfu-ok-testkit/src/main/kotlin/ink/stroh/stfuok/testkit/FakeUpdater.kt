package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.DownloadResult
import ink.stroh.stfuok.core.port.outbound.Release
import ink.stroh.stfuok.core.port.outbound.ReleaseListing
import ink.stroh.stfuok.core.port.outbound.ReleaseNotesLocation
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.ReleaseTarget
import ink.stroh.stfuok.core.port.outbound.UpdateDownloader
import ink.stroh.stfuok.core.port.outbound.UpdateInstaller
import ink.stroh.stfuok.core.port.outbound.UpdateStepResult
import ink.stroh.stfuok.core.port.outbound.UpdateVerifier

/**
 * Lists [releases]; [failing] makes the listing fail with it instead, [throwing] is thrown. Notes at
 * "https://example.org/<tag>/..." read "Neu in <tag>", except those in [missingNotes]; [fetchedNotes] records them.
 */
class FakeReleaseSource : ReleaseSource {
    val releases = mutableListOf<Release>()
    var failing: String? = null
    var throwing: RuntimeException? = null
    val missingNotes = mutableSetOf<String>()
    val fetchedNotes = mutableListOf<String>()

    override fun notes(location: String): String? {
        fetchedNotes += location
        return if (location in missingNotes) null else "Neu in " + location.removePrefix("https://example.org/").substringBefore('/')
    }

    override fun releases(): ReleaseListing = throwing?.let { throw it } ?: failing?.let { ReleaseListing.Failed(it) } ?: ReleaseListing.Listed(releases.toList())

    companion object {
        /** An installable release of [tag] with German notes and their page. */
        fun release(tag: String, preRelease: Boolean = false, draft: Boolean = false) = Release(
            tag, draft, preRelease, mapOf("de" to ReleaseNotesLocation("https://example.org/$tag/release-notes-de.md", "https://example.org/$tag/page-de")),
            ReleaseTarget.Installable("https://example.org/$tag.msi", "https://example.org/$tag.sha256", "https://example.org/$tag.minisig"),
        )
    }
}

/**
 * Downloads to "/downloads/<last part of the location>", verifies and installs, recording every call in [calls].
 * Downloads and verifications report at once, or with [deferred] only when [complete] is called (DEC J1).
 */
class FakeUpdateAdapters : UpdateDownloader, UpdateVerifier, UpdateInstaller {
    val calls = mutableListOf<String>()
    var downloadFailing: String? = null
    var verificationFailing: String? = null
    var installFailing: String? = null

    /** "download", "verify" or "install": that call throws. */
    var throwingAt: String? = null

    var deferred = false
    private val waiting = ArrayDeque<() -> Unit>()

    /** Reports every deferred download and verification, including those that follow from them. */
    fun complete() {
        while (waiting.isNotEmpty()) waiting.removeFirst()()
    }

    private fun report(result: () -> Unit) = if (deferred) waiting.addLast(result) else result()

    override fun download(location: String, done: (DownloadResult) -> Unit) {
        calls += "download $location"
        if (throwingAt == "download") throw IllegalStateException("download crashed")
        val result = downloadFailing?.let { DownloadResult.Failed(it) } ?: DownloadResult.Downloaded("/downloads/" + location.substringAfterLast('/'))
        report { done(result) }
    }

    override fun discard(file: String) {
        calls += "discard $file"
    }

    override fun verify(file: String, checksum: String, signature: String, done: (UpdateStepResult) -> Unit) {
        calls += "verify $file $checksum $signature"
        if (throwingAt == "verify") throw IllegalStateException("verify crashed")
        val result = verificationFailing?.let { UpdateStepResult.Failed(it) } ?: UpdateStepResult.Done
        report { done(result) }
    }

    override fun install(file: String): UpdateStepResult {
        calls += "install $file"
        if (throwingAt == "install") throw IllegalStateException("install crashed")
        return installFailing?.let { UpdateStepResult.Failed(it) } ?: UpdateStepResult.Done
    }
}
