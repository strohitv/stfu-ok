package ink.stroh.stfuok.adapter.youtube

import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The local receiver of Google's redirect after consent (spec/05, DEC Q4, Q101). */
class LoopbackReceiverTest {

    private val receiver = LoopbackReceiver("state-1")
    private val browser = HttpClient.newHttpClient()

    @AfterTest
    fun stop() = receiver.stop()

    /** The browser follows Google's redirect to the receiver. */
    private fun redirect(query: String): HttpResponse<String> =
        browser.send(HttpRequest.newBuilder(URI("${receiver.redirectUri}/?$query")).build(), HttpResponse.BodyHandlers.ofString())

    @Test
    fun aRedirectWithTheRightStateGivesTheCodeAndAPageForTheBrowser() {
        assertTrue(receiver.redirectUri.matches(Regex("http://127\\.0\\.0\\.1:\\d+")), receiver.redirectUri)

        val page = redirect("state=state-1&code=code-1&scope=https://www.googleapis.com/auth/youtube")

        assertEquals(Redirect.Code("code-1"), receiver.await())
        assertEquals(200, page.statusCode())
        assertEquals("text/html; charset=utf-8", page.headers().firstValue("Content-Type").orElse(""))
    }

    @Test
    fun aRedirectWithAnotherStateIsRefused() {
        redirect("state=state-of-someone-else&code=code-1")

        assertEquals(Redirect.WrongState, receiver.await())
    }

    @Test
    fun aRefusedConsentIsDenied() {
        redirect("error=access_denied&state=state-1")

        assertEquals(Redirect.Denied, receiver.await())
    }

    @Test
    fun anyOtherErrorOrAMissingCodeIsAnError() {
        val other = LoopbackReceiver("state-2")
        val noCode = LoopbackReceiver("state-3")

        browser.send(HttpRequest.newBuilder(URI("${other.redirectUri}/?error=invalid_scope&state=state-2")).build(), HttpResponse.BodyHandlers.discarding())
        browser.send(HttpRequest.newBuilder(URI("${noCode.redirectUri}/?state=state-3")).build(), HttpResponse.BodyHandlers.discarding())

        assertEquals(Redirect.Error("invalid_scope"), other.await())
        assertEquals(Redirect.Error("no code in the redirect"), noCode.await())
        other.stop()
        noCode.stop()
    }

    @Test
    fun aPastedAddressFinishesLikeTheRedirect() {
        receiver.redirectUri

        receiver.accept("  http://127.0.0.1:50123/?state=state-1&code=4%2F0Ab-pasted&scope=x ")

        assertEquals(Redirect.Code("4/0Ab-pasted"), receiver.await())
    }

    @Test
    fun stoppingEndsTheWaitAsCancelledAndClosesThePort() {
        receiver.redirectUri

        receiver.stop()

        assertEquals(Redirect.Cancelled, receiver.await())
        assertFailsWith<IOException> { redirect("state=state-1&code=late") }
    }

    @Test
    fun theLibrarysWaitGivesTheCodeOrFailsWithTheReason() {
        val denied = LoopbackReceiver("state-2")
        receiver.accept("http://127.0.0.1:1/?state=state-1&code=code-7")
        denied.accept("http://127.0.0.1:1/?state=state-2&error=access_denied")

        assertEquals("code-7", receiver.waitForCode())
        assertEquals("The sign-in did not return a code: Denied", assertFailsWith<IOException> { denied.waitForCode() }.message)
    }

    @Test
    fun pastedTextThatIsNoAddressIsAnError() {
        receiver.accept("the code is 4/0Ab")

        assertEquals(Redirect.Error("the pasted text is not an address"), receiver.await())
    }

    /** DEC X3, Q243: the page in the browser follows the language of the app. */
    @Test
    fun thePageFollowsTheLanguage() {
        val english = LoopbackReceiver("state-9", java.util.Locale.ENGLISH)
        try {
            val page = browser.send(HttpRequest.newBuilder(URI("${english.redirectUri}/?state=state-9&code=c")).build(), HttpResponse.BodyHandlers.ofString())

            assertTrue("<html lang=\"en\">" in page.body() && "Google's answer has arrived." in page.body(), page.body())
        } finally {
            english.stop()
        }
    }
}
