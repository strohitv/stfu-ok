package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.UploadRetry
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS8 (DEC Q281, Q288, Q254, Q321-Q323): the upload step that hands the playlist to the playlist service. */
class PlaylistServiceStepTest {
    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val uploads = FakeUploadPort()
    private val tasks = FakePlaylistTaskPort().apply { link(TestAccounts.A.id.value) }
    private val routine = UploadRoutine(
        queue, uploads, fs, scheduler, clock, FixedRandom(17), events,
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events),
        testNotifications(), UploadRetry(), tasks,
    )

    private fun queued(details: VideoDetails): QueueEntry {
        fs.file("/videos/a.mp4")
        return queue.add(QueueEntry(TestAccounts.A.id, null, "/videos/a.mp4", details = details))
    }

    private fun uploadVideoAndDetails() {
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())
    }

    @Test
    fun theDirectRouteAddsThePlaylistItself() {
        queued(VideoDetails(playlistId = "PL1"))
        uploadVideoAndDetails()
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("VIDEO", "DETAILS", "PLAYLIST"), uploads.requests.map { it.step.name })
        assertEquals(emptyList(), tasks.calls)
    }

    @Test
    fun theServiceRouteHandsThePlaylistToTheServiceInsteadOfAddingIt() {
        queued(VideoDetails(playlistId = "PL1", playlistViaService = true))

        uploadVideoAndDetails()

        assertEquals(listOf("VIDEO", "DETAILS"), uploads.requests.map { it.step.name })
        assertEquals(listOf("channelOf account-a", "create vid-1 PL1 null"), tasks.calls)
    }
}
