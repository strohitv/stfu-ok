package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.port.outbound.RunningStep
import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import java.time.Duration
import java.util.concurrent.atomic.AtomicLong

/**
 * CS7a1 P7 (DEC Q391): the mock's upload; nothing leaves the computer. The video step reports its progress every
 * second for ten seconds, in tenths of the file's size ([sizeOf]), and then succeeds with a made-up id ("mock-" and a
 * number); the other steps succeed at once. The steps run on [scheduler], which hands the results to the core's executor in the app.
 */
class TimedUploadPort(private val scheduler: SchedulerPort, private val sizeOf: (String) -> Long) : UploadPort {
    private val ids = AtomicLong()

    override fun start(request: StepRequest, listener: StepListener): RunningStep {
        val step = Step(request, listener)
        if (request.step == UploadStep.VIDEO) step.next() else step.succeedAtOnce()
        return step
    }

    private inner class Step(private val request: StepRequest, private val listener: StepListener) : RunningStep {
        private var tenths = 0
        private var task: ScheduledTask? = null

        fun next() {
            task = scheduler.schedule(SECOND) {
                tenths++
                listener.progress(UploadProgress(sizeOf(request.videoFile) * tenths / 10))
                if (tenths < 10) next() else listener.finished(StepOutcome.Succeeded("mock-${ids.incrementAndGet()}"))
            }
        }

        /** Thumbnail, details and playlist: at once, but after the start returned, as from YouTube. */
        fun succeedAtOnce() {
            task = scheduler.schedule(Duration.ZERO) { listener.finished(StepOutcome.Succeeded()) }
        }

        override fun cancel() {
            task?.cancel()
        }

        override fun changeBandwidthLimit(bytesPerSecond: Long?) = Unit
    }

    private companion object {
        val SECOND: Duration = Duration.ofSeconds(1)
    }
}
