package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.RunningStep
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.UploadProgress

/** An upload port whose steps the test finishes by hand. */
class FakeUploadPort : UploadPort {

    /** Every step started, in order. */
    val requests = mutableListOf<StepRequest>()
    private var listener: StepListener? = null

    /** The steps that were cancelled while they ran. */
    val cancelled = mutableListOf<StepRequest>()

    /** The bandwidth limit the running step uses now: the one of its request, or the last change. */
    var runningLimit: Long? = null
        private set

    /** The step that runs now, if any. */
    var running: StepRequest? = null
        private set

    override fun start(request: StepRequest, listener: StepListener): RunningStep {
        requests += request
        running = request
        runningLimit = request.bandwidthLimit
        this.listener = listener
        return object : RunningStep {
            override fun cancel() {
                if (running == request && this@FakeUploadPort.listener == listener) {
                    cancelled += request
                    running = null
                    this@FakeUploadPort.listener = null
                }
            }

            override fun changeBandwidthLimit(bytesPerSecond: Long?) {
                if (running == request) runningLimit = bytesPerSecond
            }
        }
    }

    /** Reports progress of the running step. */
    fun progress(confirmedBytes: Long, resumeHandle: String? = null) {
        listener!!.progress(UploadProgress(confirmedBytes, resumeHandle))
    }

    /** Reports bytes sent but not yet confirmed (DEC Q251). */
    fun sent(sentBytes: Long) {
        listener!!.progress(UploadProgress(0, null, sentBytes))
    }

    /** Ends the running step with [outcome]. */
    fun finish(outcome: StepOutcome) {
        val current = listener!!
        listener = null
        running = null
        current.finished(outcome)
    }
}
