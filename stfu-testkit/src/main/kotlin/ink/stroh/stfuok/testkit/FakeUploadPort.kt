package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.RunningStep
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort

/** An upload port whose steps the test finishes by hand. */
class FakeUploadPort : UploadPort {

    /** Every step started, in order. */
    val requests = mutableListOf<StepRequest>()
    private var listener: StepListener? = null

    override fun start(request: StepRequest, listener: StepListener): RunningStep {
        requests += request
        this.listener = listener
        return RunningStep { }
    }

    /** Reports progress of the running step. */
    fun progress(confirmedBytes: Long) {
        listener!!.progress(confirmedBytes)
    }

    /** Ends the running step with [outcome]. */
    fun finish(outcome: StepOutcome) {
        val current = listener!!
        listener = null
        current.finished(outcome)
    }
}
