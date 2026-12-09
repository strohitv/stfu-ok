package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.Release
import ink.stroh.stfuok.core.port.outbound.ReleaseListing
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.ReleaseTarget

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
