package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.EndActionResult

/** Records the end actions instead of closing the program or shutting down. */
class FakeEndActionPort : EndActionPort {
    /** Every action performed, in order. */
    val performed = mutableListOf<EndAction>()

    /** When set, every action fails with this reason (it is still recorded). */
    var failing: String? = null

    override fun perform(action: EndAction): EndActionResult {
        performed += action
        return failing?.let { EndActionResult.Failed(it) } ?: EndActionResult.Done
    }
}
