package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpRuntime
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import java.nio.file.Files
import java.nio.file.Path

/**
 * [LegacyCSharpRuntime] on the user's old stfu installation (DEC X12): the requirements on the file system (CS3 P5, P6),
 * then the [host]'s own check (CS5 P3).
 */
class FolderLegacyCSharpRuntime(
    private val host: CSharpHost,
    private val osName: String = System.getProperty("os.name"),
    private val log: System.Logger = System.getLogger(FolderLegacyCSharpRuntime::class.java.name),
) : LegacyCSharpRuntime {
    override fun check(folder: String): LegacyCSharpCheck {
        if (!osName.startsWith("Windows")) return missing(LegacyCSharpRequirement.WINDOWS, osName)
        val root = folder.trim()
        if (root.isEmpty() || !Files.isDirectory(Path.of(root))) return missing(LegacyCSharpRequirement.FOLDER, root)
        if (absent(Path.of(root), listOf(PROGRAM)).isNotEmpty()) return missing(LegacyCSharpRequirement.PROGRAM, PROGRAM)
        val lib = Path.of(root, "lib")
        absent(lib, ROSLYN).takeIf { it.isNotEmpty() }?.let { return missing(LegacyCSharpRequirement.ROSLYN, it.joinToString(", ")) }
        if (absent(lib, listOf(STANDARD_FUNCTIONS)).isNotEmpty()) return missing(LegacyCSharpRequirement.STANDARD_FUNCTIONS, STANDARD_FUNCTIONS)
        return host.check(root)
    }

    /** The [names] that are not in [directory], compared without case as on Windows. */
    private fun absent(directory: Path, names: List<String>): List<String> {
        val present = if (Files.isDirectory(directory)) Files.list(directory).use { files -> files.map { "${it.fileName}".lowercase() }.toList() } else emptyList()
        return names.filter { it.lowercase() !in present }
    }

    private fun missing(requirement: LegacyCSharpRequirement, detail: String) = LegacyCSharpCheck.Missing(requirement, detail)

    /**
     * CS5 P4: one host per video (DEC Q361 b). Each referenced assembly that did not load gives one warning (Q364); a
     * start that fails throws nothing, its session names the reason on every run (DEC QL14).
     */
    override fun open(folder: String, context: ScriptContext): ScriptSession = try {
        host.start(folder.trim(), context) { entry ->
            log.log(System.Logger.Level.WARNING, "Legacy C# Support: referenced assembly not loaded: {0}", entry)
        }
    } catch (e: RuntimeException) {
        NotStarted(e.message ?: e.javaClass.simpleName)
    }

    /** CS5 P4: the session of a host that did not start. */
    private class NotStarted(private val reason: String) : ScriptSession {
        override fun run(code: String): ScriptOutcome = ScriptOutcome.RuntimeError("the C# host did not start: $reason")

        override fun close() = Unit
    }
}

private const val PROGRAM = "STFU.AutoUploader.exe"

/** The old library whose StandardFunctions.GlobalFunctions the host reads (DEC Q357). */
private const val STANDARD_FUNCTIONS = "STFU.Lib.Youtube.Automation.dll"

/** Roslyn 1.3.2 and the two support DLLs it loads (analysis/17 1.1, section 6). */
private val ROSLYN = listOf(
    "Microsoft.CodeAnalysis.dll", "Microsoft.CodeAnalysis.CSharp.dll", "Microsoft.CodeAnalysis.Scripting.dll",
    "Microsoft.CodeAnalysis.CSharp.Scripting.dll", "System.Collections.Immutable.dll", "System.Reflection.Metadata.dll",
)
