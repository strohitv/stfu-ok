package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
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
}
