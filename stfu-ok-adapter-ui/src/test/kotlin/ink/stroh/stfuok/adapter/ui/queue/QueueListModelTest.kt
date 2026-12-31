package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.testkit.MutableClock
import java.time.Instant
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The queue list (spec/04, DEC Q144): subscribe, read all pages, follow the events. Port calls run on the core
 * executor, list changes on the JavaFX one; both executors here run at once and mark where the code runs.
 */
class QueueListModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val queue = FakeQueuePort { where == "core" }
    private val events = FakeEventPort { where == "core" }
    private val core = marking("core")
    private val model = QueueListModel(queue, events, UploadItemPresenter(messages, MutableClock()), messages, core, marking("fx"), pageSize = 2)

    /** The core publishes its events on the core executor. */
    private fun publish(event: Event) = core.execute { events.publish(event) }

    private fun view(id: Long, title: String, state: JobState = JobState.NOT_STARTED, version: Long = 1, thumbnail: String? = null, position: Long = id) =
        QueueEntryView(QueueEntryId(id), version, AccountId("a"), null, "/v/$id.mp4", state, false, VideoDetails(title = title, thumbnail = thumbnail), position = position)

    /** A real PNG of [width] x 1 pixels, as the core's preview gives it. */
    private fun png(width: Int): ByteArray = java.io.ByteArrayOutputStream().also {
        javax.imageio.ImageIO.write(java.awt.image.BufferedImage(width, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB), "png", it)
    }.toByteArray()

    private fun event(type: EventType, id: Long, data: Map<String, String> = emptyMap()) =
        Event(type, "queueEntry:$id", AccountId("a"), 1, Instant.EPOCH, data)

    private fun titles() = model.items.map { it.title.get() }

    @Test
    fun startSubscribesFirstThenReadsAllPagesInQueueOrder() {
        queue.put(view(1, "A"), view(2, "B"), view(3, "C"))
        events.subscribedBefore = { queue.calls += "subscribe" }

        model.start()

        assertEquals(listOf("subscribe", "list 0 2", "list 2 2"), queue.calls)
        assertEquals(listOf("A", "B", "C"), titles())
    }

    @Test
    fun anAddedEntryIsReadAndAppended() {
        queue.put(view(1, "A"))
        model.start()

        queue.put(view(2, "B"))
        publish(event(EventType.QUEUE_ENTRY_ADDED, 2))

        assertEquals("entry 2", queue.calls.last())
        assertEquals(listOf("A", "B"), titles())
    }

    /** An added event for an entry the list already holds (read with the pages) does not show it twice. */
    @Test
    fun anEntryIsNeverShownTwice() {
        queue.put(view(1, "A"))
        model.start()

        publish(event(EventType.QUEUE_ENTRY_ADDED, 1))

        assertEquals(listOf("A"), titles())
    }

    /** The cell keeps its view model, so a change updates the same object; an older version than shown is ignored. */
    @Test
    fun aChangedEntryIsReadAgainAndUpdatesItsItem() {
        queue.put(view(1, "A", version = 2))
        model.start()
        val item = model.items.single()

        queue.put(view(1, "A neu", JobState.PAUSED, version = 3))
        publish(event(EventType.QUEUE_ENTRY_CHANGED, 1))
        queue.put(view(1, "A alt", version = 1))
        publish(event(EventType.QUEUE_ENTRY_CHANGED, 1))

        assertEquals(listOf(item), model.items.toList())
        assertEquals("A neu" to "Pausiert", item.title.get() to item.status.get())
    }

    /** DEC N4: the items stay in position order after the load and after changes; the cells keep their view models. */
    @Test
    fun theListKeepsItsItemsInPositionOrder() {
        queue.put(view(1, "A", position = 2), view(2, "B", position = 1), view(3, "C", position = 3))
        model.start()
        val loaded = titles()
        val items = model.items.toSet()

        queue.put(view(3, "C", version = 2, position = 2), view(1, "A", version = 2, position = 3))
        publish(event(EventType.QUEUE_ENTRY_CHANGED, 3))
        publish(event(EventType.QUEUE_ENTRY_CHANGED, 1))

        assertEquals(listOf("B", "A", "C"), loaded)
        assertEquals(listOf("B", "C", "A"), titles())
        assertEquals(items, model.items.toSet())
    }

    /** DEC N5: moving up is offered except on the first item, moving down except on the last; also after changes. */
    @Test
    fun movingIsOfferedExceptPastTheEnds() {
        queue.put(view(1, "A"), view(2, "B"), view(3, "C"))
        model.start()
        val loaded = moves()

        queue.entries.remove(3)
        publish(event(EventType.QUEUE_ENTRY_REMOVED, 3))
        val removed = moves()
        queue.put(view(1, "A", version = 2, position = 2), view(2, "B", version = 2, position = 1))
        publish(event(EventType.QUEUE_ENTRY_CHANGED, 1))
        publish(event(EventType.QUEUE_ENTRY_CHANGED, 2))

        assertEquals(listOf("A: DOWN", "B: UP DOWN", "C: UP"), loaded)
        assertEquals(listOf("A: DOWN", "B: UP"), removed)
        assertEquals(listOf("B: DOWN", "A: UP"), moves())
    }

    private fun moves() = model.items.map { item ->
        "${item.title.get()}:" + listOf(ItemAction.MOVE_UP to " UP", ItemAction.MOVE_DOWN to " DOWN").filter { it.first in item.actions }.joinToString("") { it.second }
    }

    @Test
    fun aRemovedEntryLeavesTheList() {
        queue.put(view(1, "A"), view(2, "B"))
        model.start()

        publish(event(EventType.QUEUE_ENTRY_REMOVED, 1))

        assertEquals(listOf("B"), titles())
    }

    /** Step and progress events carry what the item needs, so the entry is not read again (DEC Q143). */
    @Test
    fun stepAndProgressUpdateTheItemWithoutARead() {
        queue.put(view(1, "A", JobState.RUNNING))
        model.start()
        val reads = queue.calls.size

        publish(event(EventType.UPLOAD_STEP_STARTED, 1, mapOf("step" to "VIDEO")))
        publish(event(EventType.UPLOAD_PROGRESS, 1, mapOf("confirmedBytes" to "300", "fileSize" to "1000", "videoFile" to "/v/1.mp4")))

        assertEquals("Lade Video hoch: 30 %", model.items.single().status.get())
        assertEquals(reads, queue.calls.size)
    }

    /** spec/04: JavaFX objects change only on its thread; the fakes check that the ports are called on the core one. */
    @Test
    fun theListChangesOnlyOnTheJavaFxExecutor() {
        val seen = mutableListOf<String>()
        model.items.addListener(javafx.collections.ListChangeListener { seen += where })
        queue.put(view(1, "A"))
        model.start()

        queue.put(view(2, "B"))
        publish(event(EventType.QUEUE_ENTRY_ADDED, 2))
        publish(event(EventType.QUEUE_ENTRY_REMOVED, 1))

        assertEquals(listOf("fx", "fx", "fx"), seen)
    }

    /** DEC Q141, N3, W2: each menu entry is one port call with the entry's id and the version shown; "Details bearbeiten" opens the dialog. */
    @Test
    fun menuActionsCallThePortWithTheShownVersion() {
        queue.put(view(1, "A", JobState.ERROR, version = 2))
        model.start()
        val item = model.items.single()
        val before = queue.calls.size
        val edited = mutableListOf<String>()
        model.onEditDetails = { edited += "$where $it" }

        ItemAction.entries.forEach { model.act(item, it) }
        model.skip(item, true)
        model.skip(item, false)

        assertEquals(
            listOf("RETRY", "PAUSE", "CONTINUE", "RESET", "CANCEL").map { "execute 1 2 $it" } +
                listOf("move 1 2 UP", "move 1 2 DOWN", "remove 1 2", "execute 1 2 SKIP", "execute 1 2 UNSKIP"),
            queue.calls.drop(before),
        )
        assertEquals(listOf("fx 1"), edited)
    }

    /** DEC Q141: a refused command reads the entry again and reports the German error (shown in a dialog). */
    @Test
    fun aRefusedActionReloadsTheEntryAndReportsTheError() {
        queue.put(view(1, "A", version = 2))
        model.start()
        val reported = mutableListOf<String>()
        model.onError = { reported += "$where $it" }
        queue.put(view(1, "A neu", version = 3))
        queue.refusal = UseCaseError(ErrorCode.VERSION_CONFLICT, listOf("2", "3"))

        model.act(model.items.single(), ItemAction.CANCEL)

        assertEquals("entry 1", queue.calls.last())
        assertEquals("A neu", model.items.single().title.get())
        assertEquals(listOf("fx Der Eintrag wurde inzwischen geändert (erwartet Version 2, aktuell 3). Bitte erneut versuchen."), reported)
    }

    /** DEC N5, N6: a refused move reads the entry again and reports the German error like the other actions. */
    @Test
    fun aRefusedMoveReloadsTheEntryAndReportsTheError() {
        queue.put(view(1, "A"), view(2, "B"))
        model.start()
        val reported = mutableListOf<String>()
        model.onError = { reported += "$where $it" }
        queue.refusal = UseCaseError(ErrorCode.QUEUE_ENTRY_AT_START, emptyList())

        model.act(model.items.first(), ItemAction.MOVE_UP)

        assertEquals(listOf("move 1 1 UP", "entry 1"), queue.calls.takeLast(2))
        assertEquals(listOf("fx Der Eintrag steht schon ganz oben."), reported)
    }

    @Test
    fun stoppingEndsTheSubscription() {
        model.start()

        model.stop()

        assertEquals(1 to 0, events.closed to events.subscribers.size)
    }

    /** DEC Q139: a shown item asks for its preview on the core; without one the component shows "Kein Thumbnail". */
    @Test
    fun aShownItemLoadsItsThumbnail() {
        ink.stroh.stfuok.adapter.ui.fx.FxThread.run { }
        queue.put(view(1, "A", thumbnail = "/t/a.png"), view(2, "B"))
        queue.previews[1] = png(4)
        model.start()

        model.items.forEach(model::loadThumbnail)

        assertEquals(listOf("thumbnail 1 128 72", "thumbnail 2 128 72"), queue.calls.filter { it.startsWith("thumbnail") })
        assertEquals(4.0, model.items[0].thumbnail.get()!!.width)
        assertEquals(null, model.items[1].thumbnail.get())
    }

    /** DEC Q139: kept per entry and thumbnail path, so a reused or re-added item costs no second port call. */
    @Test
    fun aThumbnailIsLoadedOnce() {
        ink.stroh.stfuok.adapter.ui.fx.FxThread.run { }
        queue.put(view(1, "A", thumbnail = "/t/a.png"))
        queue.previews[1] = png(4)
        model.start()

        model.loadThumbnail(model.items.single())
        model.loadThumbnail(model.items.single())
        publish(event(EventType.QUEUE_ENTRY_REMOVED, 1))
        publish(event(EventType.QUEUE_ENTRY_ADDED, 1))
        model.loadThumbnail(model.items.single())

        assertEquals(1, queue.calls.count { it.startsWith("thumbnail") })
        assertEquals(4.0, model.items.single().thumbnail.get()!!.width)
    }

    /** At most the newest [maxThumbnails] previews stay (200 in the app); an older one is loaded again. */
    @Test
    fun theThumbnailCacheIsLimited() {
        ink.stroh.stfuok.adapter.ui.fx.FxThread.run { }
        val small = QueueListModel(queue, events, UploadItemPresenter(messages, MutableClock()), messages, core, marking("fx"), maxThumbnails = 1)
        queue.put(view(1, "A", thumbnail = "/t/a.png"), view(2, "B", thumbnail = "/t/b.png"))
        small.start()
        small.items.forEach(small::loadThumbnail)

        publish(event(EventType.QUEUE_ENTRY_REMOVED, 1))
        publish(event(EventType.QUEUE_ENTRY_ADDED, 1))
        small.items.forEach(small::loadThumbnail)

        assertEquals(listOf(1L, 2L, 1L), queue.calls.filter { it.startsWith("thumbnail") }.map { it.split(" ")[1].toLong() })
    }

    /** DEC Q139: an edited thumbnail path shows the new image. */
    @Test
    fun aNewThumbnailPathLoadsTheNewImage() {
        ink.stroh.stfuok.adapter.ui.fx.FxThread.run { }
        queue.put(view(1, "A", thumbnail = "/t/a.png"))
        queue.previews[1] = png(4)
        model.start()
        model.loadThumbnail(model.items.single())

        queue.put(view(1, "A", version = 2, thumbnail = "/t/neu.png"))
        queue.previews[1] = png(8)
        publish(event(EventType.QUEUE_ENTRY_CHANGED, 1))
        val cleared = model.items.single().thumbnail.get()
        model.loadThumbnail(model.items.single())

        assertEquals(null, cleared)
        assertEquals(8.0, model.items.single().thumbnail.get()!!.width)
    }
}
