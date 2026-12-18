package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueCommand
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.ExecuteQueueCommand
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import ink.stroh.stfuok.core.port.inbound.RemoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.scene.image.Image
import java.io.ByteArrayInputStream
import java.time.Duration
import java.util.concurrent.Executor

/**
 * The upload queue as the list shows it (spec/04, DEC Q144). Port calls run on [core] (DEC Q31h), the list and its
 * view models change on [fx] only. Subscribes first, then reads all pages, then follows the queue events.
 */
class QueueListModel(
    private val queue: QueuePort,
    private val events: EventPort,
    private val presenter: UploadItemPresenter,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val pageSize: Int = 500,
    private val maxThumbnails: Int = 200,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    val items: ObservableList<UploadItemViewModel> = FXCollections.observableArrayList()

    private var subscription: Subscription? = null

    fun start() = core.execute {
        subscription = (events.subscribe(caller, PROGRESS_INTERVAL) { onEvent(it) } as? UseCaseResult.Success)?.value
        val all = readAll()
        fx.execute { all.forEach { showEntry(it) } }
    }

    /** Previews per entry and thumbnail path, the most recently used [maxThumbnails]; JavaFX thread only. */
    private val thumbnails = object : LinkedHashMap<String, Image?>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Image?>) = size > maxThumbnails
    }

    /**
     * Loads the thumbnail of an item a cell shows, once (DEC Q139): from the cache, else the preview on the core and
     * the image on the JavaFX thread. Called on the JavaFX thread.
     */
    fun loadThumbnail(item: UploadItemViewModel) {
        if (item.thumbnailRequested) return
        item.thumbnailRequested = true
        val key = "${item.entryId}|${item.thumbnailPath}"
        if (thumbnails.containsKey(key)) return item.thumbnail.set(thumbnails[key])
        val id = QueueEntryId(item.entryId)
        core.execute {
            val png = (queue.thumbnail(caller, id, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT) as? UseCaseResult.Success)?.value
            fx.execute {
                val image = png?.let { Image(ByteArrayInputStream(it)) }
                thumbnails[key] = image
                if ("${item.entryId}|${item.thumbnailPath}" == key) item.thumbnail.set(image)
            }
        }
    }

    /** Ends following the events, when the view closes. */
    fun stop() = core.execute {
        subscription?.close()
        subscription = null
    }

    /** Gets the German text of a refused action, on the JavaFX thread; the controller shows it in a dialog. */
    var onError: (String) -> Unit = {}

    /** "Details bearbeiten" (DEC W2): opens the edit dialog for the entry id; on the JavaFX thread. */
    var onEditDetails: (Long) -> Unit = {}

    /** A menu entry of [item] (DEC Q141), with the version it shows. */
    fun act(item: UploadItemViewModel, action: ItemAction) {
        if (action == ItemAction.EDIT_DETAILS) return fx.execute { onEditDetails(item.entryId) }
        val id = QueueEntryId(item.entryId)
        val version = item.version
        send(id) {
            when (action) {
                ItemAction.REMOVE -> queue.remove(caller, RemoveQueueEntry(id, version))
                ItemAction.MOVE_UP -> queue.move(caller, MoveQueueEntry(id, version, MoveDirection.UP))
                ItemAction.MOVE_DOWN -> queue.move(caller, MoveQueueEntry(id, version, MoveDirection.DOWN))
                else -> queue.execute(caller, ExecuteQueueCommand(id, version, COMMANDS.getValue(action)))
            }
        }
    }

    /** The "Überspringen" check item. */
    fun skip(item: UploadItemViewModel, skipped: Boolean) {
        val command = ExecuteQueueCommand(QueueEntryId(item.entryId), item.version, if (skipped) QueueCommand.SKIP else QueueCommand.UNSKIP)
        send(command.entryId) { queue.execute(caller, command) }
    }

    /** Runs [call] on the core; a refusal reads the entry again and reports the error (DEC Q141). */
    private fun send(id: QueueEntryId, call: () -> UseCaseResult<*>) = core.execute {
        val failure = call() as? UseCaseResult.Failure ?: return@execute
        val current = read(id.value)
        fx.execute {
            current?.let(::showEntry)
            onError(messages.text(failure.error.message))
        }
    }

    /** Called on the core executor by the event bus. */
    private fun onEvent(event: Event) {
        val id = event.entityId.takeIf { it.startsWith(ENTITY) }?.removePrefix(ENTITY)?.toLongOrNull() ?: return
        when (event.type) {
            EventType.QUEUE_ENTRY_ADDED, EventType.QUEUE_ENTRY_CHANGED -> read(id)?.let { view -> fx.execute { showEntry(view) } }
            EventType.QUEUE_ENTRY_REMOVED -> fx.execute {
                items.removeIf { it.entryId == id }
                offerMoves()
            }
            EventType.UPLOAD_STEP_STARTED -> event.data["step"]?.let { step -> onItem(id) { presenter.stepStarted(it, step) } }
            EventType.UPLOAD_PROGRESS -> {
                val confirmed = event.data["confirmedBytes"]?.toLongOrNull() ?: return
                val size = event.data["fileSize"]?.toLongOrNull() ?: return
                onItem(id) { presenter.progress(it, confirmed, size) }
            }
            else -> {}
        }
    }

    private fun onItem(id: Long, change: (UploadItemViewModel) -> Unit) = fx.execute {
        items.firstOrNull { it.entryId == id }?.let(change)
    }

    /** On the JavaFX thread: updates the entry's item, or adds a new one, and keeps the position order (DEC N4). */
    private fun showEntry(view: QueueEntryView) {
        val item = items.firstOrNull { it.entryId == view.id.value }
        when {
            item == null -> items += presenter.newItem(view)
            view.version >= item.version -> presenter.show(item, view)
        }
        if (items.zipWithNext().any { (before, after) -> before.position > after.position }) FXCollections.sort(items, BY_POSITION)
        offerMoves()
    }

    /** On the JavaFX thread: moving up is offered except on the first item, moving down except on the last (DEC N5). */
    private fun offerMoves() = items.forEachIndexed { index, item ->
        item.actions.offer(ItemAction.MOVE_UP, index > 0)
        item.actions.offer(ItemAction.MOVE_DOWN, index < items.lastIndex)
    }

    private fun MutableSet<ItemAction>.offer(action: ItemAction, offered: Boolean) {
        if (offered) add(action) else remove(action)
    }

    private fun read(id: Long): QueueEntryView? = (queue.entry(caller, QueueEntryId(id)) as? UseCaseResult.Success)?.value

    private fun readAll(): List<QueueEntryView> {
        val all = mutableListOf<QueueEntryView>()
        do {
            val page = (queue.list(caller, QueueQuery(page = PageRequest(all.size, pageSize))) as? UseCaseResult.Success)?.value ?: break
            all += page.items
        } while (page.items.isNotEmpty() && all.size < page.total)
        return all
    }

    private companion object {
        /** At most four progress updates per second and entry reach the list (spec/10 rule 9). */
        val PROGRESS_INTERVAL: Duration = Duration.ofMillis(250)
        const val ENTITY = "queueEntry:"
        val BY_POSITION = compareBy<UploadItemViewModel> { it.position }
        const val THUMBNAIL_WIDTH = 128
        const val THUMBNAIL_HEIGHT = 72

        val COMMANDS = mapOf(
            ItemAction.START to QueueCommand.RETRY,
            ItemAction.PAUSE to QueueCommand.PAUSE,
            ItemAction.CONTINUE to QueueCommand.CONTINUE,
            ItemAction.RESET to QueueCommand.RESET,
            ItemAction.CANCEL to QueueCommand.CANCEL,
        )
    }
}
