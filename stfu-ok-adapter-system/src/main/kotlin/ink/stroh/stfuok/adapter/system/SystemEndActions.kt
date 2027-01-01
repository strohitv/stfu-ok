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
 * The end actions of this system (ADD 8, DEC QL9, H2, H6, I1). Shutting down uses [shutdown], chosen once at startup.
 * Closing the program runs [exit] (close the app, then the JVM) on its own thread from [threads] and returns at once:
 * the app's shutdown waits for the core executor, which is the caller. Nothing is ever thrown.
 */
class SystemEndActions(
    private val shutdown: Shutdown,
    private val exit: () -> Unit,
    private val commands: EndCommandStarter,
    private val threads: ThreadFactory = ThreadFactory { task -> Thread(task, "stfu-ok-exit") },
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

    /**
     * DEC Q117, Q121, I6, I7: starts the command line or script through [commands]; with [closeApp] its output goes to
     * a log file and the program closes once it has started. A failed start keeps the program open.
     */
    override fun run(command: EndCommand, closeApp: Boolean): EndActionResult {
        val started = try {
            commands.start(command, toLogFile = closeApp)
        } catch (e: Exception) {
            return EndActionResult.Failed("${e.javaClass.simpleName}: ${e.message}")
        }
        if (started == EndActionResult.Done && closeApp) closeProgram()
        return started
    }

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
