package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.port.outbound.Release
import ink.stroh.stfuok.core.port.outbound.ReleaseNotesLocation
import ink.stroh.stfuok.core.port.outbound.ReleaseListing
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.ReleaseTarget
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Releases from the public GitHub REST API of [repository] ("owner/name"), never signed in (DEC Q10, Q126, J4). The
 * target per release (DEC Q124, Q125, Q131, J3): the asset of this [platform] with SHA256SUMS and SHA256SUMS.sig is
 * installable on Windows and macOS when the app runs from the packaged launcher and a public key is built in
 * ([verifiable]); Linux links to its package; everything else links to the release page. Release notes are the assets
 * release-notes-<language>.md (Markdown, DEC Q397), each with its file on GitHub at the release's tag; the release body
 * is ignored. Requests end after [timeout].
 */
class GitHubReleaseSource(
    private val http: HttpClient,
    private val api: URI,
    private val repository: String,
    private val platform: UpdatePlatform,
    private val verifiable: Boolean,
    private val timeout: Duration,
) : ReleaseSource {
    private val json = JsonMapper.builder().build()

    override fun releases(): ReleaseListing {
        val request = HttpRequest.newBuilder(api.resolve("/repos/$repository/releases?per_page=30"))
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", USER_AGENT)
            .timeout(timeout)
            .GET().build()
        val response = try {
            http.send(request, HttpResponse.BodyHandlers.ofString())
        } catch (e: IOException) {
            return ReleaseListing.Failed("GitHub cannot be reached: ${e.javaClass.simpleName}: ${e.message}")
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return ReleaseListing.Failed("interrupted")
        }
        return when (response.statusCode()) {
            200 -> try {
                val root = json.readTree(response.body())
                require(root.isArray) { "no list of releases" }
                ReleaseListing.Listed(root.values().map(::release))
            } catch (e: RuntimeException) {
                ReleaseListing.Failed("unreadable answer: ${e.javaClass.simpleName}: ${e.message}")
            }
            403, 429 -> ReleaseListing.Failed("GitHub answered ${response.statusCode()} (rate limit or refused)")
            else -> ReleaseListing.Failed("GitHub answered ${response.statusCode()}")
        }
    }

    override fun notes(location: String): String? = try {
        val request = HttpRequest.newBuilder(URI.create(location)).header("User-Agent", USER_AGENT).timeout(timeout).GET().build()
        http.send(request, HttpResponse.BodyHandlers.ofString()).takeIf { it.statusCode() == 200 }?.body()
    } catch (e: IOException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: InterruptedException) {
        Thread.currentThread().interrupt()
        null
    }

    private fun release(node: JsonNode): Release {
        val tag = node.path("tag_name").asString()
        val assets = node.path("assets").values().associate { it.path("name").asString() to it.path("browser_download_url").asString() }
        val notes = assets.filterKeys { NOTES.matches(it) }.entries.associate { (name, download) -> NOTES.matchEntire(name)!!.groupValues[1] to ReleaseNotesLocation(download, InstalledNotesPages.page(repository, tag, InstalledNotesPages.FOLDER + name)) }
        return Release(tag, node.path("draft").asBoolean(), node.path("prerelease").asBoolean(), notes, target(tag, node.path("html_url").asString(), assets))
    }

    private fun target(tag: String, page: String, assets: Map<String, String>): ReleaseTarget {
        val asset = platform.assetName(tag.removePrefix("v"))?.let(assets::get)
        val sums = assets[SUMS]
        val signature = assets[SIGNATURE]
        return when {
            platform.os == "linux" -> ReleaseTarget.NotifyOnly(asset ?: page)
            asset != null && sums != null && signature != null && platform.packaged && verifiable -> ReleaseTarget.Installable(asset, sums, signature)
            else -> ReleaseTarget.NotifyOnly(page)
        }
    }

    companion object {
        const val USER_AGENT = "stfu-ok-updater"
        const val SUMS = "SHA256SUMS"
        const val SIGNATURE = "SHA256SUMS.sig"
        private val NOTES = Regex("release-notes-([A-Za-z-]+)\\.md")
    }
}
