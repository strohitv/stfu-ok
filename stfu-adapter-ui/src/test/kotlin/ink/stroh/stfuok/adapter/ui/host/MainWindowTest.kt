package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.Parent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** The main window through the host frame seam (DEC Q134, Q138); the real Swing frame is covered by SwingHostIT. */
class MainWindowTest {
    private class FakeFrame : HostFrame {
        var title: String? = null
        var content: (() -> Parent)? = null
        var closeRequest: (() -> Unit)? = null
        var disposed = 0

        override fun show(title: String, content: () -> Parent, onCloseRequest: () -> Unit) {
            this.title = title
            this.content = content
            closeRequest = onCloseRequest
        }

        override fun dispose() {
            disposed++
        }
    }

    private val frame = FakeFrame()
    private val controllers = mutableListOf<Any>()
    private var closed = 0
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val window = MainWindow(messages, FxmlViews(messages) { MainController().also { controllers += it } }, frame) { closed++ }

    @Test
    fun openingShowsTheTitleFromTheBundleAndTheMainView() {
        window.open()

        assertEquals(messages.text("main.title"), frame.title)
        assertNotNull(FxThread.run { frame.content!!() })
        assertEquals(MainController::class, controllers.single()::class)
    }

    @Test
    fun closingTheWindowClosesTheApp() {
        window.open()

        frame.closeRequest!!()

        assertEquals(1, closed)
    }

    @Test
    fun theWindowIsDisposedWhenTheAppCloses() {
        window.open()

        window.close()

        assertEquals(1, frame.disposed)
        assertEquals(0, closed)
    }
}
