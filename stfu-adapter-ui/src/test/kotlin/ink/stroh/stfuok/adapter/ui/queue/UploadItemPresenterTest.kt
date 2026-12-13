package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.testkit.MutableClock
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a queue entry looks in the list (analysis/02 C2, DEC Q140-Q143, M3, M4). */
class UploadItemPresenterTest {
    private val clock = MutableClock()
    private val presenter = UploadItemPresenter(UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME), clock)

    private fun entry(state: JobState = JobState.NOT_STARTED, title: String = "", skipped: Boolean = false) =
        QueueEntryView(QueueEntryId(7), 3, AccountId("a"), null, "/videos/Folge 12.mp4", state, skipped, VideoDetails(title = title))

    @Test
    fun theTitleIsTheVideoTitleOrElseTheFileName() {
        assertEquals("Mein Video", presenter.newItem(entry(title = "Mein Video")).title.get())
        assertEquals("Folge 12.mp4", presenter.newItem(entry()).title.get())
        assertEquals("Mein Video (wird übersprungen)", presenter.newItem(entry(title = "Mein Video", skipped = true)).title.get())
    }

    /** DEC M4: the colors are in the stylesheet, the item only names its state. */
    @Test
    fun eachStateHasItsStyleClass() {
        assertEquals("upload-state-quota-reached", presenter.newItem(entry(JobState.QUOTA_REACHED)).styleClass.get())
        assertEquals("upload-state-running", presenter.newItem(entry(JobState.RUNNING)).styleClass.get())
    }
}
