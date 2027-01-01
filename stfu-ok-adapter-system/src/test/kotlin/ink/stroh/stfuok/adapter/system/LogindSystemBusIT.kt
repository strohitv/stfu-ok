package ink.stroh.stfuok.adapter.system

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The real system bus (DEC H5): only CanPowerOff is asked, never PowerOff. Linux answers with one of logind's
 * values (this machine and the CI runner have systemd); elsewhere there is no system bus and the probe fails.
 */
class LogindSystemBusIT {
    @Test
    fun logindAnswersCanPowerOffOnLinuxAndTheProbeFailsElsewhere() {
        val answer = LogindShutdown.probe()

        if (System.getProperty("os.name").lowercase().startsWith("linux")) {
            assertTrue(answer.getOrNull() in setOf("yes", "no", "challenge", "na"), "logind answered $answer")
        } else {
            assertTrue(answer.isFailure, "a system bus answered $answer")
        }
    }
}
