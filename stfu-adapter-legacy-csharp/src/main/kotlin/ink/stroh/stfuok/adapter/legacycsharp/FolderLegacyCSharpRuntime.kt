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
        if (absent(Path.of(root), listOf(PROGRAM)).isNotEmpty()) return missing(LegacyCSharpRequirement.PROGRAM, PROGRAM)
        return LegacyCSharpCheck.Met
    }

    /** The [names] that are not in [directory], compared without case as on Windows. */
    private fun absent(directory: Path, names: List<String>): List<String> {
        val present = if (Files.isDirectory(directory)) Files.list(directory).use { files -> files.map { "${it.fileName}".lowercase() }.toList() } else emptyList()
        return names.filter { it.lowercase() !in present }
    }

    private fun missing(requirement: LegacyCSharpRequirement, detail: String) = LegacyCSharpCheck.Missing(requirement, detail)

    override fun open(folder: String, context: ScriptContext): ScriptSession = TODO("CS3 test 7")
}

private const val PROGRAM = "STFU.AutoUploader.exe"
