package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import ink.stroh.stfuok.testkit.ScriptPortContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

/** CS5 test 8: the ScriptPort contract for the C# sessions, one host per session (Windows only). */
@EnabledOnOs(OS.WINDOWS)
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LegacyCSharpScriptPortContractIT : ScriptPortContract() {

    @TempDir
    lateinit var folder: Path

    /** The contract leaves its sessions open; a host that still runs keeps the test folder's DLLs open on Windows. */
    private val opened = mutableListOf<ScriptSession>()

    @AfterEach
    fun closeSessions() {
        opened.forEach { it.close() }
        HostFixture.endLeftoverHosts()
    }

    override val port: ScriptPort by lazy {
        val installation = HostFixture.installation(folder).toString()
        val runtime = FolderLegacyCSharpRuntime(LegacyCSharpHost(HostFixture.hostExe))
        object : ScriptPort {
            override fun open(context: ScriptContext) = runtime.open(installation, context).also { opened += it }
        }
    }

    override val answerCode = "40 + 2"
    override val compileErrorCode = "undefinedName"
    override val runtimeErrorCode = "int.Parse(\"x\")"
}
