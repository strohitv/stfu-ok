package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.EndActionResult
import ink.stroh.stfuok.core.port.outbound.EndCommand
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * What every end action adapter does (ADD 8, DEC H6): "nothing" is done without any effect, and no action ever
 * throws, also when the OS mechanism fails. Subclasses never let a real shutdown happen.
 */
abstract class EndActionContract {
    protected abstract val port: EndActionPort

    /** What the adapter has done so far, as text, for example "shutdown" or "exit". */
    protected abstract fun effects(): List<String>

    /** Makes the OS mechanism fail from now on. */
    protected abstract fun breakTheMechanism()

    @Test
    fun nothingIsDoneWithoutAnyEffect() {
        assertEquals(EndActionResult.Done, port.perform(EndAction.NOTHING))
        assertEquals(emptyList(), effects())
    }

    @Test
    fun noActionThrowsWhenTheMechanismFails() {
        breakTheMechanism()

        EndAction.entries.forEach { port.perform(it) }
        listOf(true, false).forEach { closeApp ->
            port.run(EndCommand.CommandLine("echo x"), closeApp)
            port.run(EndCommand.Script("/scripts/after.sh"), closeApp)
        }
    }
}
