package ink.stroh.stfuok.adapter.system

import java.io.IOException
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The real runner with a harmless program: the running JDK's launcher. */
class ProcessCommandRunnerIT {
    private val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()

    @Test
    fun theExitCodeAndTheOutputAreReported() {
        val result = ProcessCommandRunner().run(listOf(java, "-version"))

        assertEquals(0, result.exitCode)
        assertTrue("version" in result.output, result.output)
    }

    @Test
    fun aFailingProgramGivesItsExitCode() {
        assertTrue(ProcessCommandRunner().run(listOf(java, "--no-such-option")).exitCode != 0)
    }

    @Test
    fun aMissingProgramThrows() {
        assertFailsWith<IOException> { ProcessCommandRunner().run(listOf("/no/such/program-stfu-ok")) }
    }
}
