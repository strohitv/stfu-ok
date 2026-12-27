package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueCommand
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.testkit.MutableClock
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a queue entry looks in the list (analysis/02 C2, DEC Q140-Q143, M3, M4). */
class UploadItemPresenterTest {
    private val clock = MutableClock()
    private val presenter = UploadItemPresenter(UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME), clock)

    private fun entry(
        state: JobState = JobState.NOT_STARTED,
        title: String = "",
        skipped: Boolean = false,
        error: JobError? = null,
        retryAt: Instant? = null,
        notice: JobNotice? = null,
        commands: Set<QueueCommand> = emptySet(),
    ) = QueueEntryView(
        QueueEntryId(7), 3, AccountId("a"), null, "/videos/Folge 12.mp4", state, skipped, VideoDetails(title = title),
        notice = notice, error = error, retryAt = retryAt, commands = commands,
    )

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

    /** DEC M3: the old status texts (analysis/02 C2); a job that has not started says nothing. */
    @Test
    fun eachStateHasItsStatusText() {
        val texts = listOf(JobState.NOT_STARTED, JobState.RUNNING, JobState.PAUSED, JobState.CANCELED, JobState.SUCCESSFUL, JobState.INTERRUPTED)
            .map { presenter.newItem(entry(it)).status.get() }

        assertEquals(
            listOf("", "Upload wird gestartet...", "Pausiert", "Abgebrochen", "Erfolgreich hochgeladen", "Unterbrochen, wird fortgesetzt"),
            texts,
        )
    }

    /** The error and the waits of BROKE and QUOTA_REACHED (DEC Q143), times in the UI language and the clock's zone. */
    @Test
    fun anErrorOrAWaitIsNamedInTheStatus() {
        val error = presenter.newItem(entry(JobState.ERROR, error = JobError.VIDEO_FILE_MISSING)).status.get()
        val broke = presenter.newItem(entry(JobState.BROKE, retryAt = clock.instant().plus(Duration.ofSeconds(90)))).status.get()
        val quota = presenter.newItem(entry(JobState.QUOTA_REACHED, retryAt = Instant.parse("2026-01-16T08:17:00Z"))).status.get()

        assertEquals("Fehler: Die Videodatei wurde nicht gefunden.", error)
        assertEquals("Verbindungsproblem. Warte 01:30 Minuten ...", broke)
        assertEquals("YouTube-Kontingent erreicht. Warte bis 16.01.26, 08:17 ...", quota)
    }

    /** DEC Q143: the running step, the video with its percent; a re-read while running keeps the step. */
    @Test
    fun aRunningEntryShowsItsStep() {
        val item = presenter.newItem(entry(JobState.RUNNING))
        val texts = mutableListOf<String>()

        presenter.stepStarted(item, "VIDEO").also { texts += item.status.get() }
        presenter.progress(item, 250, 1000).also { texts += item.status.get() }
        presenter.show(item, entry(JobState.RUNNING)).also { texts += item.status.get() }
        listOf("THUMBNAIL", "DETAILS", "PLAYLIST").forEach { presenter.stepStarted(item, it); texts += item.status.get() }
        presenter.show(item, entry(JobState.SUCCESSFUL)).also { texts += item.status.get() }

        assertEquals(
            listOf(
                "Lade Video hoch: 0 %", "Lade Video hoch: 25 %", "Lade Video hoch: 25 %", "Lade Thumbnail hoch...",
                "Editiere das Video...", "Füge das Video der Playlist hinzu...", "Erfolgreich hochgeladen",
            ),
            texts,
        )
    }

    /** The bar: the video's share while it uploads, moving (-1) in the other running moments, full when done. */
    @Test
    fun theProgressBarFollowsTheUpload() {
        val item = presenter.newItem(entry(JobState.RUNNING))
        val values = mutableListOf(item.progress.get())

        presenter.progress(item, 250, 1000).also { values += item.progress.get() }
        presenter.stepStarted(item, "DETAILS").also { values += item.progress.get() }
        presenter.show(item, entry(JobState.SUCCESSFUL)).also { values += item.progress.get() }
        presenter.show(item, entry(JobState.PAUSED)).also { values += item.progress.get() }

        assertEquals(listOf(-1.0, 0.25, -1.0, 1.0, 0.0), values)
    }

    /**
     * The second line while the video uploads: time since the step started, and the time left at the rate between
     * the first and the latest progress (a resumed upload does not start at zero), so only from the second progress on.
     */
    @Test
    fun theTimeUsedAndLeftFollowTheProgress() {
        val item = presenter.newItem(entry(JobState.RUNNING))
        presenter.stepStarted(item, "VIDEO")

        clock.advance(Duration.ofSeconds(10))
        presenter.progress(item, 100, 1000)
        val first = item.detail.get()
        clock.advance(Duration.ofSeconds(60))
        presenter.progress(item, 400, 1000)

        assertEquals("", first)
        assertEquals("Bisher benötigt: 00:01:10, verbleibende Zeit: 00:02:00", item.detail.get())
    }

    /** spec/05, DEC Q34f: why an upload started over; the time line wins while the video uploads. */
    @Test
    fun withoutATimeLineTheSecondLineTellsTheNotice() {
        val item = presenter.newItem(entry(JobState.INTERRUPTED, notice = JobNotice.RESTARTED_FILE_CHANGED))
        val notice = item.detail.get()
        presenter.show(item, entry(JobState.PAUSED))

        assertEquals("Die Videodatei hat sich geändert, der Upload beginnt von vorn.", notice)
        assertEquals("", item.detail.get())
    }

    /** DEC Q140, Q141: the menu offers what the core accepts now; removing is always offered. */
    @Test
    fun theMenuOffersTheCommandsTheEntryAccepts() {
        val error = presenter.newItem(entry(JobState.ERROR, commands = setOf(QueueCommand.RETRY, QueueCommand.CANCEL, QueueCommand.SKIP, QueueCommand.UNSKIP, QueueCommand.RESET)))
        val running = presenter.newItem(entry(JobState.RUNNING, commands = setOf(QueueCommand.PAUSE, QueueCommand.CANCEL)))
        val paused = presenter.newItem(entry(JobState.PAUSED, commands = setOf(QueueCommand.CONTINUE)))

        assertEquals(setOf(ItemAction.START, ItemAction.CANCEL, ItemAction.RESET, ItemAction.REMOVE), error.actions.toSet() - ItemAction.EDIT_DETAILS)
        assertEquals(setOf(ItemAction.PAUSE, ItemAction.CANCEL, ItemAction.REMOVE), running.actions.toSet() - ItemAction.EDIT_DETAILS)
        assertEquals(setOf(ItemAction.CONTINUE, ItemAction.REMOVE), paused.actions.toSet() - ItemAction.EDIT_DETAILS)
    }

    /** DEC W2, Q254: "Details bearbeiten" in every state, also after the upload succeeded (replaces "but SUCCESSFUL"). */
    @Test
    fun detailsCanBeEditedAlsoAfterTheUploadSucceeded() {
        val waiting = presenter.newItem(entry(JobState.NOT_STARTED, commands = setOf(QueueCommand.SKIP)))
        val done = presenter.newItem(entry(JobState.SUCCESSFUL, commands = emptySet()))

        assertEquals(listOf(true, true), listOf(ItemAction.EDIT_DETAILS in waiting.actions, ItemAction.EDIT_DETAILS in done.actions))
    }

    /** "Überspringen" is checked when the entry is skipped and can be used while the core accepts SKIP or UNSKIP. */
    @Test
    fun theSkipItemFollowsTheEntry() {
        val skipped = presenter.newItem(entry(JobState.NOT_STARTED, skipped = true, commands = setOf(QueueCommand.SKIP, QueueCommand.UNSKIP)))
        val done = presenter.newItem(entry(JobState.SUCCESSFUL))

        assertEquals(true to true, skipped.skipped.get() to skipped.skipEnabled.get())
        assertEquals(false to false, done.skipped.get() to done.skipEnabled.get())
    }

    /** AC4 test 12, P8 (WCAG 1.4.1): a state that has a colour also says itself in its own text. */
    @Test
    fun everyColouredStateAlsoSaysItsStateInText() {
        val coloured = listOf(JobState.RUNNING, JobState.SUCCESSFUL, JobState.ERROR, JobState.PAUSED, JobState.BROKE, JobState.QUOTA_REACHED, JobState.CANCELED)

        val texts = coloured.map { presenter.newItem(entry(it)).status.get() }

        assertEquals(coloured.size, texts.filter { it.isNotBlank() }.toSet().size, texts.toString())
    }
}
