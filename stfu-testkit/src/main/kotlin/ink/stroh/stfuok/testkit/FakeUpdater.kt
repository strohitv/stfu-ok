package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.DownloadResult
import ink.stroh.stfuok.core.port.outbound.Release
import ink.stroh.stfuok.core.port.outbound.ReleaseListing
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.ReleaseTarget
import ink.stroh.stfuok.core.port.outbound.UpdateDownloader
import ink.stroh.stfuok.core.port.outbound.UpdateInstaller
import ink.stroh.stfuok.core.port.outbound.UpdateStepResult
import ink.stroh.stfuok.core.port.outbound.UpdateVerifier

/** Lists [releases]; [failing] makes the listing fail with it instead, [throwing] is thrown. */
class FakeReleaseSource : ReleaseSource {
    val releases = mutableListOf<Release>()
    var failing: String? = null
    var throwing: RuntimeException? = null

    override fun releases(): ReleaseListing = throwing?.let { throw it } ?: failing?.let { ReleaseListing.Failed(it) } ?: ReleaseListing.Listed(releases.toList())

    companion object {
        /** An installable release of [tag] with German notes. */
        fun release(tag: String, preRelease: Boolean = false, draft: Boolean = false) = Release(
            tag, draft, preRelease, mapOf("de" to "Neu in $tag"),
            ReleaseTarget.Installable("https://example.org/$tag.msi", "https://example.org/$tag.sha256", "https://example.org/$tag.minisig"),
        )
    }
}

/** Downloads to "/downloads/<last part of the location>", verifies and installs, recording every call in [calls]. */
class FakeUpdateAdapters : UpdateDownloader, UpdateVerifier, UpdateInstaller {
    val calls = mutableListOf<String>()
    var downloadFailing: String? = null
    var verificationFailing: String? = null
    var installFailing: String? = null

    /** "download", "verify" or "install": that call throws. */
    var throwingAt: String? = null

    override fun download(location: String): DownloadResult {
        calls += "download $location"
        if (throwingAt == "download") throw IllegalStateException("download crashed")
        return downloadFailing?.let { DownloadResult.Failed(it) } ?: DownloadResult.Downloaded("/downloads/" + location.substringAfterLast('/'))
    }

    override fun discard(file: String) {
        calls += "discard $file"
    }

    override fun verify(file: String, checksum: String, signature: String): UpdateStepResult {
        calls += "verify $file $checksum $signature"
        if (throwingAt == "verify") throw IllegalStateException("verify crashed")
        return verificationFailing?.let { UpdateStepResult.Failed(it) } ?: UpdateStepResult.Done
    }

    override fun install(file: String): UpdateStepResult {
        calls += "install $file"
        if (throwingAt == "install") throw IllegalStateException("install crashed")
        return installFailing?.let { UpdateStepResult.Failed(it) } ?: UpdateStepResult.Done
    }
}
