package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import org.junit.jupiter.api.Test
import java.util.Collections
import kotlin.test.assertEquals

/**
 * Contract every [UploadPort] must fulfil: the fake and the YouTube adapter (C7, spec/05, E4a). YouTube, as the
 * implementation sees it, takes every upload and gives it [videoId].
 */
abstract class UploadPortContract {

    protected val videoId = "vid-contract"

    /** The size of the video file of every test: more than one part of an upload. */
    protected val size = 600 * 1024

    protected abstract fun createPort(): UploadPort

    /** A video file of [size] bytes the port can read. */
    protected abstract fun videoFile(): String

    /**
     * YouTube takes the upload that was started last; [whileRunning] runs after YouTube confirmed a first part and
     * before the end. Returns when the port is done with the step: its outcome told or dropped.
     */
    protected abstract fun youTubeTakesTheUpload(whileRunning: () -> Unit = {})

    /** "progress <bytes>" and "finished <outcome>", in the order the listener heard them. */
    protected class Events : StepListener {
        val heard: MutableList<String> = Collections.synchronizedList(mutableListOf())

        /** The resume handle of each progress, in order. */
        val handles: MutableList<String?> = Collections.synchronizedList(mutableListOf())

        override fun progress(progress: UploadProgress) {
            heard += "progress ${progress.confirmedBytes}"
            handles += progress.resumeHandle
        }

        override fun finished(outcome: StepOutcome) {
            heard += "finished $outcome"
        }
    }

    private fun videoStep(limit: Long? = null) =
        StepRequest(AccountId("UC-contract"), UploadStep.VIDEO, videoFile(), null, VideoDetails(title = "Contract"), bandwidthLimit = limit)

    @Test
    fun aVideoStepEndsWithItsVideoIdAfterProgressThatGrowsToTheFileSize() {
        val events = Events()

        createPort().start(videoStep(), events)
        youTubeTakesTheUpload()

        val progress = events.heard.dropLast(1).map { it.removePrefix("progress ").toLong() }
        assertEquals("finished ${StepOutcome.Succeeded(videoId)}", events.heard.last())
        assertEquals(listOf(true, size.toLong()), listOf(progress.zipWithNext().all { (a, b) -> a <= b }, progress.lastOrNull()))
    }

    /** spec/05, DEC Q34a: a video step tells its handle with every progress; started again with it, it goes on. */
    @Test
    fun aCancelledVideoStepStartedAgainWithItsHandleGoesOn() {
        val port = createPort()
        val first = Events()
        val running = port.start(videoStep(), first)
        youTubeTakesTheUpload { running.cancel() }
        val second = Events()

        port.start(videoStep().copy(resumeHandle = first.handles.last()), second)
        youTubeTakesTheUpload()

        val progress = second.heard.dropLast(1).map { it.removePrefix("progress ").toLong() }
        assertEquals(listOf(true, true), listOf(first.handles.isNotEmpty(), (first.handles + second.handles).all { it != null }))
        assertEquals(listOf(true, size.toLong()), listOf(progress.first() > 0, progress.last()))
        assertEquals("finished ${StepOutcome.Succeeded(videoId)}", second.heard.last())
    }

    @Test
    fun aCancelledStepTellsNothingMore() {
        val events = Events()
        val running = createPort().start(videoStep(), events)
        var heardBeforeCancel = emptyList<String>()

        youTubeTakesTheUpload {
            running.cancel()
            heardBeforeCancel = events.heard.toList()
        }

        assertEquals(heardBeforeCancel, events.heard.toList())
        assertEquals(emptyList(), events.heard.filter { it.startsWith("finished") })
    }

    /** DEC Q38: the limit may change while the step runs, and after its end, without harm to the upload. */
    @Test
    fun aLimitChangedWhileTheStepRunsOrAfterItsEndLeavesTheUploadIntact() {
        val events = Events()
        val running = createPort().start(videoStep(limit = 10_000_000), events)

        youTubeTakesTheUpload { running.changeBandwidthLimit(null) }
        running.changeBandwidthLimit(5)

        assertEquals("finished ${StepOutcome.Succeeded(videoId)}", events.heard.last())
        assertEquals(1, events.heard.count { it.startsWith("finished") })
    }
}
