package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.EndActionResult
import ink.stroh.stfuok.core.port.outbound.EndCommand

/** Records the end actions instead of closing the program, shutting down or starting commands. */
class FakeEndActionPort : EndActionPort {
    /** Every action performed, in order. */
    val performed = mutableListOf<EndAction>()

    /** Every command started, as "command <text> close=<closeApp>" or "script <path> close=<closeApp>". */
    val commands = mutableListOf<String>()

    /** When set, every action fails with this reason (it is still recorded). */
    var failing: String? = null

    override fun perform(action: EndAction): EndActionResult {
        performed += action
        return result()
    }

    override fun run(command: EndCommand, closeApp: Boolean): EndActionResult {
        commands += when (command) {
            is EndCommand.CommandLine -> "command ${command.text} close=$closeApp"
            is EndCommand.Script -> "script ${command.path} close=$closeApp"
        }
        return result()
    }

    private fun result() = failing?.let { EndActionResult.Failed(it) } ?: EndActionResult.Done
}
