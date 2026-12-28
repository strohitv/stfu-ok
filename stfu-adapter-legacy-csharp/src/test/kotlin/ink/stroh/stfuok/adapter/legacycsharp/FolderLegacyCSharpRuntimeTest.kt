package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals

/** CS3 P5, P6: the requirements of the old installation, checked in order on the file system. */
class FolderLegacyCSharpRuntimeTest {

    @TempDir
    lateinit var folder: Path

    private val windows = FolderLegacyCSharpRuntime("Windows 11")

    /** DEC Q362: on macOS and Linux the first requirement is not met. */
    @Test
    fun anotherSystemThanWindowsDoesNotMeetTheFirstRequirement() {
        val check = FolderLegacyCSharpRuntime("Linux").check(folder.toString())

        assertEquals(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.WINDOWS, "Linux"), check)
    }

    /** CS3 P5 point 2: the folder must be set and exist. */
    @Test
    fun aBlankOrMissingFolderDoesNotMeetTheSecondRequirement() {
        val missingFolder = folder.resolve("weg").toString()

        assertEquals(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.FOLDER, ""), windows.check(" "))
        assertEquals(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.FOLDER, missingFolder), windows.check(missingFolder))
    }

    /** CS3 P5 point 3: the old program is in the folder; names count without case, as on Windows. */
    @Test
    fun withoutTheOldProgramTheThirdRequirementIsNotMet() {
        val without = windows.check(folder.toString())
        Files.createFile(folder.resolve("stfu.autouploader.EXE"))
        val with = windows.check(folder.toString())

        assertEquals(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.PROGRAM, "STFU.AutoUploader.exe"), without)
        assertEquals(false, (with as? LegacyCSharpCheck.Missing)?.requirement == LegacyCSharpRequirement.PROGRAM)
    }

    /** CS3 P5 point 4: the Roslyn DLLs and their support DLLs in lib, every missing one named. */
    @Test
    fun withoutTheRoslynDllsTheFourthRequirementIsNotMetAndNamesEachMissingOne() {
        Files.createFile(folder.resolve("STFU.AutoUploader.exe"))
        val withoutLib = windows.check(folder.toString())
        val lib = Files.createDirectory(folder.resolve("lib"))
        listOf("microsoft.codeanalysis.DLL", "Microsoft.CodeAnalysis.Scripting.dll", "System.Collections.Immutable.dll")
            .forEach { Files.createFile(lib.resolve(it)) }
        val partly = windows.check(folder.toString())

        assertEquals(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.ROSLYN, ROSLYN.joinToString(", ")), withoutLib)
        assertEquals(
            LegacyCSharpCheck.Missing(
                LegacyCSharpRequirement.ROSLYN,
                "Microsoft.CodeAnalysis.CSharp.dll, Microsoft.CodeAnalysis.CSharp.Scripting.dll, System.Reflection.Metadata.dll",
            ),
            partly,
        )
    }

    /** CS3 P5 point 5, DEC Q357: the old library with the standard functions in lib. */
    @Test
    fun withoutTheStandardFunctionsTheFifthRequirementIsNotMet() {
        val lib = installation()

        val without = windows.check(folder.toString())
        Files.createFile(lib.resolve("STFU.Lib.Youtube.Automation.dll"))
        val with = windows.check(folder.toString())

        assertEquals(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.STANDARD_FUNCTIONS, "STFU.Lib.Youtube.Automation.dll"), without)
        assertEquals(false, (with as? LegacyCSharpCheck.Missing)?.requirement == LegacyCSharpRequirement.STANDARD_FUNCTIONS)
    }

    /** CS3 P7: with every file there, the host is still missing until CS5; no session can be opened. */
    @Test
    fun withEveryFileThereTheHostIsStillMissingInThisBuild() {
        Files.createFile(installation().resolve("STFU.Lib.Youtube.Automation.dll"))

        val check = windows.check(folder.toString())
        val open = runCatching { windows.open(folder.toString(), ScriptContext(emptyMap(), emptyList())) }

        assertEquals(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.DOTNET, "no host in this build"), check)
        assertEquals("no host in this build", (open.exceptionOrNull() as? IllegalStateException)?.message)
    }

    /** The old program and the Roslyn DLLs; gives the lib folder. */
    private fun installation(): Path {
        Files.createFile(folder.resolve("STFU.AutoUploader.exe"))
        val lib = Files.createDirectory(folder.resolve("lib"))
        ROSLYN.forEach { Files.createFile(lib.resolve(it)) }
        return lib
    }

    private companion object {
        val ROSLYN = listOf(
            "Microsoft.CodeAnalysis.dll", "Microsoft.CodeAnalysis.CSharp.dll", "Microsoft.CodeAnalysis.Scripting.dll",
            "Microsoft.CodeAnalysis.CSharp.Scripting.dll", "System.Collections.Immutable.dll", "System.Reflection.Metadata.dll",
        )
    }
}
