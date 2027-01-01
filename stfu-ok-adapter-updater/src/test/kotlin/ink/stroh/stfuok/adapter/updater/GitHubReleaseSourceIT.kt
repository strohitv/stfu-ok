package ink.stroh.stfuok.adapter.updater

import com.sun.net.httpserver.HttpServer
import ink.stroh.stfuok.core.port.outbound.Release
import ink.stroh.stfuok.core.port.outbound.ReleaseListing
import ink.stroh.stfuok.core.port.outbound.ReleaseNotesLocation
import ink.stroh.stfuok.core.port.outbound.ReleaseTarget
import org.junit.jupiter.api.AfterEach
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The GitHub REST API as the release source (DEC Q125, Q126, Q131, J2-J4), against a local HTTP server that answers
 * like GitHub; nothing leaves this machine.
 */
class GitHubReleaseSourceIT {
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    private val base = "http://127.0.0.1:${server.address.port}"
    private var status = 200
    private var body = ""
    private val requests = mutableListOf<Map<String, List<String>>>()
    private val paths = mutableListOf<String>()

    init {
        server.createContext("/") { exchange ->
            synchronized(requests) {
                requests += exchange.requestHeaders.mapKeys { it.key.lowercase() }
                paths += exchange.requestURI.toString()
            }
            val path = exchange.requestURI.path
            val (code, text) = when {
                path.startsWith("/repos/") -> status to body
                path == "/notes/release-notes-de.html" -> 200 to "<h1>Neu</h1>"
                else -> 404 to ""
            }
            val bytes = text.toByteArray()
            exchange.sendResponseHeaders(code, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    @AfterEach
    fun stop() = server.stop(0)

    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
    private val windows = UpdatePlatform("windows", "x64", packaged = true, linuxPackage = null)

    private fun source(platform: UpdatePlatform = windows, verifiable: Boolean = true, api: String = base) =
        GitHubReleaseSource(http, URI.create(api), "me/stfu", platform, verifiable, Duration.ofSeconds(5))

    private fun asset(name: String) = """{"name": "$name", "browser_download_url": "$base/download/$name"}"""

    private fun release(tag: String, vararg assets: String, draft: Boolean = false, preRelease: Boolean = false) = """
        {"tag_name": "$tag", "draft": $draft, "prerelease": $preRelease, "html_url": "$base/releases/$tag",
         "body": "ignored", "assets": [${assets.joinToString { asset(it) }}]}
    """

    private val everything = arrayOf(
        "stfu-ok-1.2.0-windows-x64.msi", "stfu-ok-1.2.0-macos-aarch64.zip", "stfu-ok-1.2.0-linux-x64.deb",
        "stfu-ok-1.2.0-linux-x64.rpm", "SHA256SUMS", "SHA256SUMS.sig", "release-notes-de.md", "release-notes-en.md",
    )

    private fun publish(vararg releases: String) {
        body = "[${releases.joinToString()}]"
    }

    private fun listed(source: GitHubReleaseSource = source()): List<Release> = (source.releases() as ReleaseListing.Listed).releases

    @Test
    fun tagDraftAndPreReleaseAreRead() {
        publish(release("v1.2.0", *everything), release("v1.3.0-beta.1", draft = true, preRelease = true))

        assertEquals(listOf(Triple("v1.2.0", false, false), Triple("v1.3.0-beta.1", true, true)), listed().map { Triple(it.tag, it.draft, it.preRelease) })
    }

    @Test
    fun windowsGetsItsMsiWithTheChecksumsAndTheirSignature() {
        publish(release("v1.2.0", *everything))

        assertEquals(
            ReleaseTarget.Installable("$base/download/stfu-ok-1.2.0-windows-x64.msi", "$base/download/SHA256SUMS", "$base/download/SHA256SUMS.sig"),
            listed().single().target,
        )
    }

    @Test
    fun macOsGetsItsZip() {
        publish(release("v1.2.0", *everything))

        val target = listed(source(UpdatePlatform("macos", "aarch64", packaged = true, linuxPackage = null))).single().target

        assertEquals("$base/download/stfu-ok-1.2.0-macos-aarch64.zip", (target as ReleaseTarget.Installable).download)
    }

    /** DEC Q131: Linux links to the package of its family, or to the release page without one. */
    @Test
    fun linuxLinksToTheMatchingPackageOrTheReleasePage() {
        publish(release("v1.2.0", *everything))

        val targets = listOf("deb", "rpm", null).map { listed(source(UpdatePlatform("linux", "x64", packaged = true, linuxPackage = it))).single().target }

        assertEquals(
            listOf(
                ReleaseTarget.NotifyOnly("$base/download/stfu-ok-1.2.0-linux-x64.deb"),
                ReleaseTarget.NotifyOnly("$base/download/stfu-ok-1.2.0-linux-x64.rpm"),
                ReleaseTarget.NotifyOnly("$base/releases/v1.2.0"),
            ),
            targets,
        )
    }

    /** DEC Q125: without the asset or the checksum files only the release page is offered. */
    @Test
    fun aMissingAssetOrChecksumFileGivesTheReleasePage() {
        publish(
            release("v1.2.0", "SHA256SUMS", "SHA256SUMS.sig"),
            release("v1.2.1", "stfu-ok-1.2.1-windows-x64.msi", "SHA256SUMS.sig"),
            release("v1.2.2", "stfu-ok-1.2.2-windows-x64.msi", "SHA256SUMS"),
        )

        assertEquals(listOf("v1.2.0", "v1.2.1", "v1.2.2").map { ReleaseTarget.NotifyOnly("$base/releases/$it") }, listed().map { it.target })
    }

    /** DEC Q124, J3: without a public key, or outside the packaged launcher, nothing is installed. */
    @Test
    fun withoutAPublicKeyOrAPackagedLauncherOnlyTheReleasePageIsOffered() {
        publish(release("v1.2.0", *everything))

        val targets = listOf(source(verifiable = false), source(windows.copy(packaged = false))).map { listed(it).single().target }

        assertEquals(List(2) { ReleaseTarget.NotifyOnly("$base/releases/v1.2.0") }, targets)
    }

    /**
     * DEC Q125, J2: the notes are listed per language as addresses; the release body is ignored. AC7 test 7: the
     * Markdown assets (HTML ones no longer), each with its file on GitHub at the release's tag.
     */
    @Test
    fun theReleaseNotesAreListedPerLanguage() {
        publish(release("v1.2.0", *everything, "release-notes-fr.html"))

        val page = "https://github.com/me/stfu/blob/v1.2.0/stfu-ok-app/src/main/resources/release-notes"
        assertEquals(
            mapOf(
                "de" to ReleaseNotesLocation("$base/download/release-notes-de.md", "$page/release-notes-de.md"),
                "en" to ReleaseNotesLocation("$base/download/release-notes-en.md", "$page/release-notes-en.md"),
            ),
            listed().single().notes,
        )
    }

    @Test
    fun theNotesAreFetchedAndMissingOnesAreNull() {
        assertEquals("<h1>Neu</h1>", source().notes("$base/notes/release-notes-de.html"))
        assertNull(source().notes("$base/notes/release-notes-fr.html"))
    }

    /** DEC Q126: the public API without sign-in, with GitHub's headers and a generic name. */
    @Test
    fun theRequestAsksTheRepositoryWithoutSignIn() {
        publish()

        source().releases()

        val headers = requests.single()
        assertEquals(listOf("/repos/me/stfu/releases?per_page=30"), paths)
        assertEquals(listOf("application/vnd.github+json"), headers["accept"])
        assertEquals(listOf("2022-11-28"), headers["x-github-api-version"])
        assertEquals(listOf("stfu-ok-updater"), headers["user-agent"])
        assertNull(headers["authorization"])
    }

    /** DEC Q66, Q126: every problem is a failed check with its reason, never an exception. */
    @Test
    fun problemsAreAFailedListingWithTheirReason() {
        val reasons = listOf(500 to "[]", 403 to "{}", 200 to "{not json").map { (code, text) ->
            status = code
            body = text
            (source().releases() as ReleaseListing.Failed).reason
        }
        val closed = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { it.localPort }
        val unreachable = source(api = "http://127.0.0.1:$closed").releases()

        assertTrue(reasons[0].contains("500"), reasons[0])
        assertTrue(reasons[1].contains("403") && reasons[1].contains("rate limit"), reasons[1])
        assertTrue(reasons[2].startsWith("unreadable answer"), reasons[2])
        assertTrue(unreachable is ReleaseListing.Failed && unreachable.reason.startsWith("GitHub cannot be reached"), "$unreachable")
        assertNull(source(api = "http://127.0.0.1:$closed").notes("http://127.0.0.1:$closed/notes"))
    }
}
