package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueCommand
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
        item.version = view.version
        item.position = view.position
        if (view.details.thumbnail != item.thumbnailPath) {
            item.thumbnailPath = view.details.thumbnail
            item.thumbnailRequested = false
            item.thumbnail.set(null)
        }
        val title = view.details.title.ifBlank { view.videoFile.substringAfterLast('/').substringAfterLast('\\') }
        item.title.set(if (view.skipped) messages.text("queue.item.skipped", title) else title)
        item.running = view.state == JobState.RUNNING
        item.successful = view.state == JobState.SUCCESSFUL
        if (!item.running) {
            item.step = null
            item.firstProgress = null
        }
        item.status.set(if (item.step != null) stepText(item) else stateText(view))
        item.progress.set(progressOf(item))
        if (item.firstProgress == null) item.detail.set(view.notice?.let { messages.text("queue.notice.${it.name}") } ?: "")
        // DEC Q254: details can be edited in every state, also after the upload succeeded.
        val actions = view.commands.mapNotNull { ACTIONS[it] }.toSet() + ItemAction.REMOVE + ItemAction.EDIT_DETAILS
        item.actions.retainAll(actions)
        item.actions.addAll(actions)
        item.skipped.set(view.skipped)
        item.skipEnabled.set(QueueCommand.SKIP in view.commands || QueueCommand.UNSKIP in view.commands)
        item.styleClass.set("upload-state-" + view.state.name.lowercase().replace('_', '-'))
    }

    /** A step of a running job starts (UPLOAD_STEP_STARTED); a new video step counts from zero. */
    fun stepStarted(item: UploadItemViewModel, step: String) {
        item.step = step
        item.stepStartedAt = clock.instant()
        item.firstProgress = null
        if (step == VIDEO) item.confirmedBytes = 0
        item.status.set(stepText(item))
        item.progress.set(progressOf(item))
    }

    /** UPLOAD_PROGRESS of the video step. */
    fun progress(item: UploadItemViewModel, confirmedBytes: Long, fileSize: Long) {
        item.step = VIDEO
        item.confirmedBytes = confirmedBytes
        item.fileSize = fileSize
        val now = clock.instant()
        val first = item.firstProgress ?: (now to confirmedBytes).also { item.firstProgress = it }
        item.status.set(stepText(item))
        item.progress.set(progressOf(item))
        item.detail.set(timeLine(item, first, now))
    }

    private fun timeLine(item: UploadItemViewModel, first: Pair<Instant, Long>, now: Instant): String {
        val seconds = Duration.between(first.first, now).toMillis() / 1000.0
        val bytes = item.confirmedBytes - first.second
        if (seconds <= 0 || bytes <= 0) return ""
        val left = Duration.ofSeconds(((item.fileSize - item.confirmedBytes) / (bytes / seconds)).toLong())
        val used = Duration.between(item.stepStartedAt ?: first.first, now)
        return messages.text("queue.time", duration(used), duration(left))
    }

    private fun duration(duration: Duration): String =
        messages.text("queue.duration", duration.toHours(), duration.toMinutesPart(), duration.toSecondsPart())

    private fun progressOf(item: UploadItemViewModel): Double = when {
        item.successful -> 1.0
        item.running && item.step == VIDEO && item.fileSize > 0 -> item.confirmedBytes.toDouble() / item.fileSize
        item.running -> -1.0
        else -> 0.0
    }

    private fun stepText(item: UploadItemViewModel): String =
        if (item.step == VIDEO) messages.text("queue.step.VIDEO", percent(item)) else messages.text("queue.step.${item.step}")

    private fun percent(item: UploadItemViewModel): Long = if (item.fileSize > 0) item.confirmedBytes * 100 / item.fileSize else 0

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

    private companion object {
        const val VIDEO = "VIDEO"

        /** DEC Q141; SKIP and UNSKIP drive the check item instead. */
        val ACTIONS = mapOf(
            QueueCommand.RETRY to ItemAction.START,
            QueueCommand.PAUSE to ItemAction.PAUSE,
            QueueCommand.CONTINUE to ItemAction.CONTINUE,
            QueueCommand.RESET to ItemAction.RESET,
            QueueCommand.CANCEL to ItemAction.CANCEL,
        )
    }
}
