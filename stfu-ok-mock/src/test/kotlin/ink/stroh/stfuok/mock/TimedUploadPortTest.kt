package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import ink.stroh.stfuok.testkit.ManualScheduler
import ink.stroh.stfuok.testkit.MutableClock
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** CS7a1 test 6 (P7): the video step takes 10 s with its progress, then succeeds; nothing leaves the computer. */
class TimedUploadPortTest {
    private val scheduler = ManualScheduler(MutableClock())
    private val port = TimedUploadPort(scheduler) { 1000L }
    private val heard = mutableListOf<Any>()
    private val listener = object : StepListener {
        override fun progress(progress: UploadProgress) {
            heard += progress.confirmedBytes
        }

        override fun finished(outcome: StepOutcome) {
            heard += outcome
        }
    }

    private fun request(step: UploadStep) = StepRequest(AccountId("UC-stfu-ok-mock"), step, "/videos/a.mp4", if (step == UploadStep.VIDEO) null else "mock-1", VideoDetails())

    @Test
    fun theVideoStepReportsItsProgressEverySecondForTenSecondsThenSucceeds() {
        port.start(request(UploadStep.VIDEO), listener)
        val atOnce = heard.toList()
        scheduler.advance(Duration.ofSeconds(1))
        val afterOne = heard.toList()
        scheduler.advance(Duration.ofSeconds(9))

        assertEquals(emptyList(), atOnce)
        assertEquals(listOf<Any>(100L), afterOne)
        assertEquals(listOf<Any>(100L, 200L, 300L, 400L, 500L, 600L, 700L, 800L, 900L, 1000L), heard.dropLast(1))
        val id = assertIs<StepOutcome.Succeeded>(heard.last()).videoId
        assertTrue(id != null && id.startsWith("mock-"), "$id")
    }

    @Test
    fun theOtherStepsSucceedAtOnce() {
        listOf(UploadStep.THUMBNAIL, UploadStep.DETAILS, UploadStep.PLAYLIST).forEach { port.start(request(it), listener) }
        scheduler.advance(Duration.ZERO)

        assertEquals(List<Any>(3) { StepOutcome.Succeeded() }, heard.toList())
    }

    @Test
    fun aCancelledVideoStepReportsNothingMore() {
        val running = port.start(request(UploadStep.VIDEO), listener)
        scheduler.advance(Duration.ofSeconds(3))
        running.cancel()
        scheduler.advance(Duration.ofSeconds(20))

        assertEquals(listOf<Any>(100L, 200L, 300L), heard)
        assertEquals(0, scheduler.pendingTasks)
    }
}
