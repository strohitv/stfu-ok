package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.EndAction

/** Outbound port: carries out an end action on this OS (ADD 8, DEC QL9); one adapter per OS, a safe no-op fallback. */
interface EndActionPort {
    /** Nothing, close the program or shut down. */
    fun perform(action: EndAction): EndActionResult

    /**
     * Starts [command] and does not wait for it (DEC Q117, I1); with [closeApp] the app closes once it has started
     * (DEC Q121). Done means started.
     */
    fun run(command: EndCommand, closeApp: Boolean): EndActionResult
}

/** What the command line and script end actions start (DEC Q114, Q115). */
sealed interface EndCommand {
    /** Runs through the OS shell. */
    data class CommandLine(val text: String) : EndCommand

    /** An OS script file (.bat, .cmd, .ps1, .sh or any executable file). */
    data class Script(val path: String) : EndCommand
}

sealed interface EndActionResult {
    data object Done : EndActionResult

    /** The action did not happen; [reason] is for the log. */
    data class Failed(val reason: String) : EndActionResult
}
