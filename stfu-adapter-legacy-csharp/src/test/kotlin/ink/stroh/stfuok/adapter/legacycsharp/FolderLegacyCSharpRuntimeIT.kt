package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** CS5: the runtime with the host the app builds itself (DEC Q372 a), on a test installation (Windows only). */
@EnabledOnOs(OS.WINDOWS)
@Timeout(value = 120, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class FolderLegacyCSharpRuntimeIT {

    @TempDir
    lateinit var folder: Path

    @AfterEach
    fun endLeftoverHosts() = HostFixture.endLeftoverHosts()

    private fun installation() = HostFixture.installation(Files.createDirectory(folder.resolve("old")))

    /** CS5 tests 1 and 4: the real csc.exe builds the host from the resources, and the test installation is MET. */
    @Test
    fun theTestInstallationIsMetWithTheHostTheAppBuilds() {
        val data = folder.resolve("data")
        val runtime = FolderLegacyCSharpRuntime(LegacyCSharpHost(HostBuild(data)::hostExe))

        val check = runtime.check(installation().toString())

        assertEquals(LegacyCSharpCheck.Met, check)
        assertTrue(Files.isRegularFile(data.resolve(HostBuild.HOST_NAME)))
    }

    /** CS5 test 4, P2: without csc.exe requirement 6 is not met, and the reason names the path. */
    @Test
    fun withoutCscRequirementSixIsNotMetNamingThePath() {
        val csc = folder.resolve("kein").resolve("csc.exe")
        val runtime = FolderLegacyCSharpRuntime(LegacyCSharpHost(HostBuild(folder.resolve("data"), csc)::hostExe))

        val check = runtime.check(installation().toString()) as LegacyCSharpCheck.Missing

        assertEquals(LegacyCSharpRequirement.DOTNET, check.requirement)
        assertTrue("$csc" in check.detail, check.detail)
    }
}
