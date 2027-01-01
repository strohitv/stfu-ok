package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.oauth.Redirect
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

/** The library's receiver interface and the page language on the shared receiver (DEC Q101, X3, Q243). */
class LoopbackReceiverTest {

    private val receiver = LoopbackReceiver("state-1")
    private val browser = HttpClient.newHttpClient()

    @AfterTest
    fun stop() = receiver.stop()

    @Test
    fun theLibrarysWaitGivesTheCodeOrFailsWithTheReason() {
        val denied = LoopbackReceiver("state-2")
        receiver.accept("http://127.0.0.1:1/?state=state-1&code=code-7")
        denied.accept("http://127.0.0.1:1/?state=state-2&error=access_denied")

        assertEquals("code-7", receiver.waitForCode())
        assertEquals("The sign-in did not return a code: Denied", assertFailsWith<IOException> { denied.waitForCode() }.message)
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
