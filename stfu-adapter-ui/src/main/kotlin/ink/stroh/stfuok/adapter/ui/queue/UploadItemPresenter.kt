package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import java.time.Clock

/** Turns queue entries and their events into what an upload item shows (analysis/02 C2, DEC Q140-Q143, M3, M4). */
class UploadItemPresenter(private val messages: UiMessages, private val clock: Clock) {

    fun newItem(view: QueueEntryView): UploadItemViewModel = UploadItemViewModel(view.id.value).also { show(it, view) }

    fun show(item: UploadItemViewModel, view: QueueEntryView) {
        val title = view.details.title.ifBlank { view.videoFile.substringAfterLast('/').substringAfterLast('\\') }
        item.title.set(if (view.skipped) messages.text("queue.item.skipped", title) else title)
        item.status.set(messages.text("queue.state.${view.state.name}"))
        item.styleClass.set("upload-state-" + view.state.name.lowercase().replace('_', '-'))
    }
}
