package ink.stroh.stfuok.adapter.ui.playlistservice

import java.io.IOException
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7b P7: the window opens the sign-in address and learns whether the browser came up (PS7a P4). */
class WindowBrowserTest {
    @Test
    fun theAnswerTellsWhetherTheBrowserOpenedTheAddress() {
        val opened = mutableListOf<URI>()
        val working = WindowBrowser({ opened += it })
        val failing = WindowBrowser({ throw IOException("no browser") })

        assertEquals(listOf(true, false, false), listOf(working.open("https://accounts.google.com/x"), failing.open("https://a"), working.open("not an address ::")))
        assertEquals(listOf(URI("https://accounts.google.com/x")), opened)
    }
}
