package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Turns queue entries and their events into what an upload item shows (analysis/02 C2, DEC Q140-Q143, M3, M4). */
class UploadItemPresenter(private val messages: UiMessages, private val clock: Clock) {

    fun newItem(view: QueueEntryView): UploadItemViewModel = UploadItemViewModel(view.id.value).also { show(it, view) }

    fun show(item: UploadItemViewModel, view: QueueEntryView) {
        val title = view.details.title.ifBlank { view.videoFile.substringAfterLast('/').substringAfterLast('\\') }
        item.title.set(if (view.skipped) messages.text("queue.item.skipped", title) else title)
        item.status.set(stateText(view))
        item.styleClass.set("upload-state-" + view.state.name.lowercase().replace('_', '-'))
    }

    private fun stateText(view: QueueEntryView): String = when (view.state) {
        JobState.ERROR -> messages.text("queue.state.ERROR", view.error?.let { messages.text("queue.error.${it.name}") } ?: "")
        JobState.BROKE -> messages.text("queue.state.BROKE", waitLeft(view.retryAt))
        JobState.QUOTA_REACHED -> messages.text("queue.state.QUOTA_REACHED", view.retryAt?.let { dateTime.format(it) } ?: "")
        else -> messages.text("queue.state.${view.state.name}")
    }

    private fun waitLeft(retryAt: Instant?): String {
        val left = retryAt?.let { Duration.between(clock.instant(), it) }?.takeIf { !it.isNegative } ?: Duration.ZERO
        return messages.text("queue.wait", left.toMinutes(), left.toSecondsPart())
    }

    private val dateTime = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(messages.locale).withZone(clock.zone)
}
