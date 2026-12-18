package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q224: the notes show in a WebView; a link opens in the system browser, the notes stay. */
class NotesViewTest {
    @Test
    fun aLinkOpensInTheBrowserAndTheNotesStay() {
        val links = mutableListOf<String>()
        val view = FxThread.run {
            NotesView { links += it }.also {
                it.show("<p>Neu: <a href=\"https://example.org/neu\">mehr</a></p>")
                it.webView.engine.load("https://example.org/neu")
            }
        }
        val location = FxThread.run { view.webView.engine.location }

        assertEquals(listOf("https://example.org/neu"), links)
        assertEquals(false, location.startsWith("https://"))
    }
}
