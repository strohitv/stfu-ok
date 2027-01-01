package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FakeUploadPortTest {

    private val port = FakeUploadPort()
    private val received = mutableListOf<String>()
    private val listener = object : StepListener {
        override fun progress(progress: UploadProgress) {
            received += "progress ${progress.confirmedBytes}"
        }

        override fun finished(outcome: StepOutcome) {
            received += outcome.toString()
        }
    }
    private val request = StepRequest(TestAccounts.A.id, UploadStep.VIDEO, "/videos/a.mp4", null, VideoDetails())

    @Test
    fun aStartedStepIsRecordedAndFinishedByTheTest() {
        port.start(request, listener)

        port.progress(100)
        port.finish(StepOutcome.Succeeded("vid-1"))

        assertEquals(listOf(request), port.requests)
        assertEquals(listOf("progress 100", "Succeeded(videoId=vid-1)"), received)
    }

    @Test
    fun aCancelledStepIsNoLongerRunning() {
        val running = port.start(request, listener)

        running.cancel()

        assertEquals(listOf(request), port.cancelled)
        assertNull(port.running)
    }

    @Test
    fun theRunningStepUsesTheLimitOfItsRequestUntilItIsChanged() {
        val running = port.start(request.copy(bandwidthLimit = 500_000), listener)
        val first = port.runningLimit

        running.changeBandwidthLimit(250_000)

        assertEquals(listOf<Long?>(500_000, 250_000), listOf(first, port.runningLimit))
    }
}
