package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.paths.PathsController
import ink.stroh.stfuok.adapter.ui.archive.ArchiveController
import ink.stroh.stfuok.adapter.ui.archive.fakeArchiveController
import ink.stroh.stfuok.adapter.ui.paths.fakePathsController
import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.account.AccountModel
import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort
import ink.stroh.stfuok.adapter.ui.queue.QueueController
import ink.stroh.stfuok.adapter.ui.speedlimit.FakeBandwidthLimitPort
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitModel
import ink.stroh.stfuok.adapter.ui.queue.QueueListModel
import ink.stroh.stfuok.adapter.ui.queue.UploadItemPresenter
import ink.stroh.stfuok.testkit.MutableClock
import javafx.scene.Parent
import javafx.scene.control.TabPane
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
        val visibility = mutableListOf<String>()

        override fun hide() {
            visibility += "hide"
        }

        override fun bringBack() {
            visibility += "back"
        }

        override fun show(title: String, content: () -> Parent, onCloseRequest: () -> Unit) {
            this.title = title
            this.content = content
            closeRequest = onCloseRequest
        }

        override fun dispose() {
            disposed++
        }

        override fun replace(title: String, content: () -> Parent) {
            this.title = title
            this.content = content
        }
    }

    private val frame = FakeFrame()
    private val controllers = mutableListOf<Any>()
    private var closed = 0
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = java.util.concurrent.Executor { it.run() }
    private val views = FxmlViews(messages) { type ->
        when (type) {
            SpeedLimitController::class.java -> SpeedLimitController(SpeedLimitModel(FakeBandwidthLimitPort(), messages, now, now)) {}
            ink.stroh.stfuok.adapter.ui.run.RunControlController::class.java -> ink.stroh.stfuok.adapter.ui.run.fakeRunControlController(messages, now)
            PathsController::class.java -> fakePathsController(messages, now)
            ArchiveController::class.java -> fakeArchiveController(messages, now)
            QueueController::class.java -> QueueController(
                QueueListModel(FakeQueuePort(), FakeEventPort(), UploadItemPresenter(messages, MutableClock()), messages, now, now),
                messages,
            )
            else -> MainController(AccountModel(FakeAccountPort(), FakeEventPort(), messages, now, now), { _, _ -> }, { _, _ -> }, {}, {})
        }.also { controllers += it }
    }
    private val window = MainWindow(messages, views, frame) { closed++ }

    @Test
    fun openingShowsTheTitleFromTheBundleAndTheMainView() {
        window.open()

        assertEquals(messages.text("main.title"), frame.title)
        assertNotNull(FxThread.run { frame.content!!() })
        assertEquals(MainController::class, controllers.first()::class)
    }

    /**
     * DEC Q144, Q161, Q198: the main view is a TabPane with the tabs "Warteschlange" (queue view), "Zu überwachende Pfade"
     * and "Videos, die nicht hochgeladen werden sollen" (archive table).
     */
    @Test
    fun theMainViewHasTheQueueTab() {
        window.open()

        val tabs = FxThread.run { (frame.content!!().lookup(".tab-pane") as TabPane).tabs.map { it.text to ((it.content.lookup(".list-view") ?: it.content.lookup(".table-view")) != null) } }

        assertEquals(listOf("Warteschlange" to true, "Zu überwachende Pfade" to true, "Videos, die nicht hochgeladen werden sollen" to true), tabs)
        assertEquals(listOf(MainController::class, QueueController::class, ink.stroh.stfuok.adapter.ui.run.RunControlController::class, SpeedLimitController::class, PathsController::class, ArchiveController::class), controllers.map { it::class })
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

    /** DEC X2, Q230, KB4 P4: closing is only reported (the app decides: hide or ask); hide hides, "show" brings it back. */
    @Test
    fun closingIsReportedHideHidesAndShowBringsItBack() {
        val requests = mutableListOf<String>()
        val background = MainWindow(messages, views, frame) { requests += "close requested" }
        background.open()

        frame.closeRequest!!()
        val afterRequest = frame.visibility.toList()
        background.hide()
        background.bringBack()

        assertEquals(emptyList(), afterRequest)
        assertEquals(listOf("hide", "back"), frame.visibility)
        assertEquals(listOf("close requested"), requests)
    }

    /** DEC X5, Q247: a language switch builds the main view again with the new texts and title; the selected tab stays. */
    @Test
    fun aLanguageSwitchBuildsTheViewAgainOnTheSameTab() {
        window.open()
        FxThread.run { (frame.content!!().lookup(".tab-pane") as TabPane).selectionModel.select(2) }

        messages.switchTo(UiLanguage("en"))
        val (tabs, selected) = FxThread.run {
            val tabPane = frame.content!!().lookup(".tab-pane") as TabPane
            tabPane.tabs.map { it.text } to tabPane.selectionModel.selectedIndex
        }

        assertEquals(messages.text("main.title"), frame.title)
        assertEquals(listOf("Queue", "Watched paths", "Videos that should not be uploaded"), tabs)
        assertEquals(2, selected)
    }
}
