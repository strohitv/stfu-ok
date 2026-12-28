package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpRuntime
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import java.nio.file.Files
import java.nio.file.Path

/** [LegacyCSharpRuntime] on the user's old stfu installation (DEC X12, CS3 P5, P6): the requirements on the file system. */
class FolderLegacyCSharpRuntime(private val osName: String = System.getProperty("os.name")) : LegacyCSharpRuntime {
    override fun check(folder: String): LegacyCSharpCheck {
        if (!osName.startsWith("Windows")) return missing(LegacyCSharpRequirement.WINDOWS, osName)
        val root = folder.trim()
        if (root.isEmpty() || !Files.isDirectory(Path.of(root))) return missing(LegacyCSharpRequirement.FOLDER, root)
        return LegacyCSharpCheck.Met
    }

    private fun missing(requirement: LegacyCSharpRequirement, detail: String) = LegacyCSharpCheck.Missing(requirement, detail)

    override fun open(folder: String, context: ScriptContext): ScriptSession = TODO("CS3 test 7")
}
