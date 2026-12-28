package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** CS4: the real host, built with the .NET Framework's csc.exe, on a test installation with Roslyn 1.3.2 (Windows only). */
@EnabledOnOs(OS.WINDOWS)
class LegacyCSharpHostIT {

    @TempDir
    lateinit var folder: Path

    private val host = LegacyCSharpHost(HostFixture.hostExe)
    private val context = ScriptContext(emptyMap(), emptyList())

    /** The host processes of this test still running. */
    private fun hostsLeft() =
        ProcessHandle.current().children().filter { it.info().command().orElse("").endsWith(HostFixture.HOST_NAME) }.count()

    /** CS4 test 2. */
    @Test
    fun aSessionOnTheTestInstallationIsReady() {
        val session = host.start(HostFixture.installation(folder).toString(), context)

        assertEquals(emptyList(), session.warnings)
        session.close()
    }

    /** CS4 test 2: without lib the host names the missing DLL and ends. */
    @Test
    fun withoutRoslynTheHostFailsNamingTheDllAndEnds() {
        Files.createFile(folder.resolve("STFU.AutoUploader.exe"))

        val error = runCatching { host.start(folder.toString(), context) }.exceptionOrNull()

        assertTrue("Microsoft.CodeAnalysis.CSharp.Scripting.dll" in error?.message.orEmpty(), "${error?.message}")
        assertEquals(0, hostsLeft())
    }
}
