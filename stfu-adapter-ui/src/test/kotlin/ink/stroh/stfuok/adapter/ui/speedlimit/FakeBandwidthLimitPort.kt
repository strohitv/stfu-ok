package ink.stroh.stfuok.adapter.ui.speedlimit

import ink.stroh.stfuok.core.domain.BandwidthLimit
import ink.stroh.stfuok.core.port.inbound.BandwidthLimitPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** Records the calls, where they ran ([onCore] tells whether the caller is on the core executor) and the callers. */
class FakeBandwidthLimitPort(private val onCore: () -> Boolean = { true }) : BandwidthLimitPort {
    var stored = BandwidthLimit()
    var readRefusal: UseCaseError? = null
    var setRefusal: UseCaseError? = null
    val calls = mutableListOf<String>()
    val callers = mutableListOf<CallerContext>()
    val set = mutableListOf<BandwidthLimit>()

    override fun bandwidthLimit(caller: CallerContext): UseCaseResult<BandwidthLimit> {
        record("bandwidthLimit", caller)
        return readRefusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(stored)
    }

    override fun setBandwidthLimit(caller: CallerContext, limit: BandwidthLimit): UseCaseResult<BandwidthLimit> {
        record("setBandwidthLimit", caller)
        setRefusal?.let { return UseCaseResult.Failure(it) }
        set += limit
        stored = limit
        return UseCaseResult.Success(stored)
    }

    private fun record(call: String, caller: CallerContext) {
        calls += call + if (onCore()) "" else " off core"
        callers += caller
    }
}
