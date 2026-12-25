package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.oauth.Pkce
import java.net.URI
import java.net.URLDecoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS7a items 11-15, P7 (DEC Q279): the tab "Kanäle". */
class ChannelsModelTest {
    private val fake = FakePlaylistServiceClient()
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val waiter = QueueExecutor()
    private val texts = WindowTexts(Locale.GERMAN)
    private val connection = ConnectionModel(fake, "pi.local", texts, worker, fx)
    private val opened = mutableListOf<String>()
    private var browserWorks = true
    private val model = ChannelsModel(fake, texts, worker, fx, connection, browser = { opened += it; browserWorks }, waiter = waiter)

    private var session: SignInSession? = null
    private val sessions = mutableListOf<SignInSession>()
    private var finished = 0

    init {
        model.onSignInStarted = { session = it; sessions += it }
        model.onSignInFinished = { finished++ }
    }

    @AfterTest
    fun cancel() = sessions.forEach(SignInSession::cancel)

    private fun parameters(address: String): Map<String, String> =
        URI(address).rawQuery.split("&").associate { it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8) }

    /** The browser follows Google's redirect to the window's receiver. */
    private fun redirect(redirectUri: String, query: String) {
        HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI("$redirectUri/?$query")).build(), HttpResponse.BodyHandlers.discarding())
    }

    private fun linkInService(id: String, title: String) {
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel(id, title, "1//r"))
        fake.link(LinkJson("c", "v", "http://127.0.0.1:1"))
    }

    @Test
    fun theListShowsTitleChannelIdAndWhetherASignInIsNeeded() {
        linkInService("UC-1", "Kanal")
        linkInService("UC-2", "Zweiter")

        model.load()
        settle(worker, fx)

        assertEquals(listOf("Kanal (UC-1)", "Zweiter (UC-2)"), model.rows.map { it.text })
        assertEquals("Kanal (UC-1) (Anmeldung erforderlich)", ChannelRow.of(ChannelJson(1, "Kanal", "UC-1", needsSignIn = true), texts).text)
    }

    @Test
    fun linkingOpensTheConsentPageAndTheRedirectLinksTheChannelWithCodeVerifierAndRedirectUri() {
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//r"))

        model.startLink()
        settle(worker, fx)

        val address = session!!.address
        assertEquals(listOf(address), opened)
        val query = parameters(address)
        assertEquals(FakePlaylistServiceClient.CLIENT_ID, query["client_id"])
        redirect(query.getValue("redirect_uri"), "state=${query["state"]}&code=code-1")
        waiter.runAll()
        settle(worker, fx)

        val request = fake.youTube.linkRequests.single()
        assertEquals(listOf("code-1", query["redirect_uri"]), listOf(request.code, request.redirectUri))
        assertEquals(query["code_challenge"], Pkce.challenge(request.codeVerifier))
        assertEquals(listOf("Kanal (UC-1)"), model.rows.map { it.text })
        assertEquals(1, finished)
    }

    /** Starts a sign-in and gives its session and its consent parameters. */
    private fun started(): Pair<SignInSession, Map<String, String>> {
        model.startLink()
        settle(worker, fx)
        val started = session!!
        session = null
        return started to parameters(started.address)
    }

    private fun finish() {
        waiter.runAll()
        settle(worker, fx)
    }

    @Test
    fun aPastedAddressFinishesLikeTheRedirectAndEveryFailureShowsItsTextWithoutLinking() {
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//r"))
        val (pasted, pastedQuery) = started()
        pasted.paste("http://127.0.0.1:1/?state=${pastedQuery["state"]}&code=code-2")
        finish()
        assertEquals("code-2", fake.youTube.linkRequests.single().code)
        assertEquals(1, finished)

        val (foreign, _) = started()
        foreign.paste("http://127.0.0.1:1/?state=someone-else&code=code-3")
        finish()
        assertEquals("Diese Antwort gehört nicht zu dieser Anmeldung. Bitte starte die Anmeldung neu.", foreign.error.get())

        val (denied, deniedQuery) = started()
        denied.paste("http://127.0.0.1:1/?state=${deniedQuery["state"]}&error=access_denied")
        finish()
        assertEquals("Du hast den Zugriff bei Google nicht erlaubt.", denied.error.get())

        fake.youTube.linkAnswer = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "invalid_grant")
        val (refused, refusedQuery) = started()
        refused.paste("http://127.0.0.1:1/?state=${refusedQuery["state"]}&code=code-4")
        finish()
        assertEquals("Google hat die Anmeldung abgelehnt. Bitte melde dich noch einmal an.", refused.error.get())

        val (cancelled, _) = started()
        cancelled.cancel()
        finish()
        assertEquals("", cancelled.error.get())
        assertEquals(1, finished)
        assertTrue(fake.youTube.linkRequests.map { it.code } == listOf("code-2", "code-4"))
    }

    @Test
    fun aBrowserThatCannotBeOpenedLeavesTheAddressToCopy() {
        val (opened, _) = started()
        assertFalse(opened.browserFailed)

        browserWorks = false
        val (notOpened, _) = started()
        assertTrue(notOpened.browserFailed)
        assertTrue(notOpened.address.startsWith("https://accounts.google.com/"))
    }

    @Test
    fun unlinkingAsksWithTheTitleAndThenRemovesTheChannelAndReadsAgain() {
        linkInService("UC-1", "Kanal")
        model.load()
        settle(worker, fx)
        val questions = mutableListOf<String>()
        var changed = 0
        model.onChannelsChanged = { changed++ }

        model.confirm = { questions += it; false }
        model.unlink(model.rows.single())
        settle(worker, fx)
        assertEquals(1, model.rows.size)

        model.confirm = { questions += it; true }
        model.unlink(model.rows.single())
        settle(worker, fx)
        assertEquals(emptyList(), model.rows)
        assertEquals(1, changed)
        assertEquals(List(2) { "Kanal Kanal und alle seine Aufgaben entfernen?" }, questions)
    }
}
