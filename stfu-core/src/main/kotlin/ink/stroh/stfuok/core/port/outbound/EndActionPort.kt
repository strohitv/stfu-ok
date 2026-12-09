package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.EndAction

/** Outbound port: carries out an end action on this OS (ADD 8, DEC QL9); one adapter per OS, a safe no-op fallback. */
interface EndActionPort {
    fun perform(action: EndAction): EndActionResult
}

sealed interface EndActionResult {
    data object Done : EndActionResult

    /** The action did not happen; [reason] is for the log. */
    data class Failed(val reason: String) : EndActionResult
}
