package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.BandwidthLimit

/** Inbound port for the upload speed limit (ADD 5, DEC Q35-Q38). */
interface BandwidthLimitPort {
    @RequiresPermission(Permission.READ)
    fun bandwidthLimit(caller: CallerContext): UseCaseResult<BandwidthLimit>

    /** Applies at once, also to the running upload (DEC Q38). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun setBandwidthLimit(caller: CallerContext, limit: BandwidthLimit): UseCaseResult<BandwidthLimit>
}
