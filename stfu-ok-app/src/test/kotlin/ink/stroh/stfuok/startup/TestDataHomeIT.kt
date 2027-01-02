package ink.stroh.stfuok.startup

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import org.junit.jupiter.api.Assumptions.assumeFalse
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * BUG7 test 2 (Failsafe, where RN3 fell back): a test that sets no folder of its own must not reach the user's real data folder (RN3 wrote a database
 * there); the test run's default application data directory is below the module's target/ (not on macOS, where it
 * comes from the home folder).
 */
class TestDataHomeIT {
    @Test
    fun theDefaultDataFolderOfTheTestRunIsBelowTarget() {
        val os = System.getProperty("os.name")
        assumeFalse(os.startsWith("Mac"))

        val folder = ApplicationDataDirectory.of(os, System.getProperty("user.home"), System.getenv()).toAbsolutePath()

        assertTrue(folder.startsWith(Path.of("target").toAbsolutePath()), "the test run's data folder is $folder")
    }
}
