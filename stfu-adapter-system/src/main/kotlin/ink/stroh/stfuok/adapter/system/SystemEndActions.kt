package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.EndActionResult
import ink.stroh.stfuok.core.port.outbound.EndCommand
import java.util.concurrent.ThreadFactory

/** Shuts this computer down, or says why it cannot (DEC H3-H6). */
fun interface Shutdown {
    fun shutDown(): EndActionResult
}

/**
 * The end actions of this system (ADD 8, DEC QL9, H2, H6). Shutting down uses [shutdown], chosen once at startup.
 * Closing the program runs [exit] (close the app, then the JVM) on its own thread from [threads] and returns at once:
 * the app's shutdown waits for the core executor, which is the caller. Nothing is ever thrown.
 */
class SystemEndActions(
    private val shutdown: Shutdown,
    private val exit: () -> Unit,
    private val threads: ThreadFactory = ThreadFactory { task -> Thread(task, "stfu-exit") },
) : EndActionPort {
    private val log = System.getLogger(SystemEndActions::class.java.name)

    override fun perform(action: EndAction): EndActionResult = try {
        when (action) {
            EndAction.NOTHING -> EndActionResult.Done
            EndAction.CLOSE_PROGRAM -> closeProgram()
            EndAction.SHUT_DOWN -> shutdown.shutDown()
            EndAction.RUN_COMMAND, EndAction.RUN_SCRIPT -> EndActionResult.Failed("$action needs its command line or script")
        }
    } catch (e: Exception) {
        EndActionResult.Failed("${e.javaClass.simpleName}: ${e.message}")
    }

    /** Replaced by the per-OS command runner later in step E12b. */
    override fun run(command: EndCommand, closeApp: Boolean): EndActionResult = EndActionResult.Failed("running commands is not supported yet")

    private fun closeProgram(): EndActionResult {
        threads.newThread {
            try {
                exit()
            } catch (e: Exception) {
                log.log(System.Logger.Level.WARNING, "Closing the program failed: {0}", e.toString())
            }
        }.start()
        return EndActionResult.Done
    }
}
