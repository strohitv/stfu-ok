package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.testkit.MutableClock
import ink.stroh.stfuok.adapter.ui.speedlimit.FakeBandwidthLimitPort
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitModel
import javafx.scene.control.CheckBox
import javafx.scene.control.ListView
import javafx.scene.layout.VBox
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The queue view (DEC Q144): its controller starts the list model and gives the ListView the upload item cells. */
class QueueControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val queue = FakeQueuePort().apply {
        put(QueueEntryView(QueueEntryId(1), 1, AccountId("a"), null, "/v/1.mp4", JobState.NOT_STARTED, false, VideoDetails(title = "A")))
    }
    private val now = Executor { it.run() }
    private val errors = mutableListOf<String>()
    private val edited = mutableListOf<Long>()
    private val model = QueueListModel(queue, FakeEventPort(), UploadItemPresenter(messages, MutableClock()), messages, now, now)
    private val views = FxmlViews(messages) { type ->
        when (type) {
            SpeedLimitController::class.java -> SpeedLimitController(SpeedLimitModel(FakeBandwidthLimitPort(), messages, now, now)) {}
            ink.stroh.stfuok.adapter.ui.run.RunControlController::class.java -> ink.stroh.stfuok.adapter.ui.run.fakeRunControlController(messages, now)
            else -> QueueController(model, messages, { errors += it }) { _, id -> edited += id }
        }
    }

    @Test
    fun theQueueViewListsTheEntriesInUploadItemCells() {
        val (titles, cell) = FxThread.run {
            @Suppress("UNCHECKED_CAST")
            val list = views.load("queue").lookup(".list-view") as ListView<UploadItemViewModel>
            list.items.map { it.title.get() } to list.cellFactory.call(list)
        }

        assertEquals(listOf("A"), titles)
        assertIs<UploadItemCell>(cell)
    }

    /** DEC Q152, S1, Q205: the run controls sit above the list, the speed limit row under it. */
    @Test
    fun theRunControlsAreAboveAndTheSpeedLimitRowUnderTheList() {
        val texts = FxThread.run {
            (views.load("queue") as VBox).children.map { node -> (node.lookup(".check-box") as? CheckBox)?.text ?: node.styleClass.first() }
        }

        assertEquals(listOf("Programmenden abwarten", "list-view", "Uploadgeschwindigkeit pro Job limitieren auf:"), texts)
    }

    /** DEC Q141: a refused action is shown to the user (a dialog in the app). */
    @Test
    fun aRefusedActionIsShown() {
        FxThread.run { views.load("queue") }

        model.onError("Der Eintrag wurde inzwischen geändert.")

        assertEquals(listOf("Der Eintrag wurde inzwischen geändert."), errors)
    }

    /** DEC W2: "Details bearbeiten" opens the edit dialog for the entry. */
    @Test
    fun editingTheDetailsOpensTheDialog() {
        FxThread.run {
            views.load("queue")
            model.act(model.items.single(), ItemAction.EDIT_DETAILS)
        }

        assertEquals(listOf(1L), edited)
    }
}
