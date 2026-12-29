package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.LegacyCSharpSupport
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import ink.stroh.stfuok.core.domain.LegacyCSharpSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** CS3 P4, P5: the folder of the old installation and the requirements check of Legacy C# Support. */
class LegacyCSharpSupportTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val settings = InMemoryLegacyCSharpSettingsRepository()
    private val runtime = FakeLegacyCSharpRuntime()
    private val port = PermissionEnforcement.protect(LegacyCSharpSupportPort::class.java, LegacyCSharpSupport(settings, runtime))
    private val configurer = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ, Permission.CHANGE_CONFIGURATION))
    private val nobody = CallerContext(CallerKind.WEB_CLIENT, emptySet())

    /** CS3 P4: blank until saved; stored as given; saving needs EDIT_SCRIPTS, reading READ. */
    @Test
    fun theFolderIsBlankUntilSavedAndSavingNeedsTheScriptPermission() {
        val before = port.folder(caller)
        val saved = port.saveFolder(caller, """C:\Tools\stfu""")
        val denied = port.saveFolder(configurer, """D:\anders""")

        assertEquals(UseCaseResult.Success(""), before)
        assertEquals(UseCaseResult.Success("""C:\Tools\stfu"""), saved)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("EDIT_SCRIPTS"))), denied)
        assertEquals(LegacyCSharpSettings("""C:\Tools\stfu"""), settings.load())
        assertEquals(UseCaseResult.Success("""C:\Tools\stfu"""), port.folder(configurer))
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("READ"))), port.folder(nobody))
    }

    /** CS3 P5: the requirements of the saved folder are checked on every call, so a later fix counts at once. */
    @Test
    fun theRequirementsOfTheSavedFolderAreCheckedOnEveryCall() {
        settings.save(LegacyCSharpSettings("""C:\Tools\stfu"""))
        runtime.answer = LegacyCSharpCheck.Missing(LegacyCSharpRequirement.PROGRAM, "STFU.AutoUploader.exe")

        val first = port.requirements(caller)
        runtime.answer = LegacyCSharpCheck.Met
        val second = port.requirements(caller)

        assertEquals(UseCaseResult.Success(LegacyCSharpCheck.Missing(LegacyCSharpRequirement.PROGRAM, "STFU.AutoUploader.exe")), first)
        assertEquals(UseCaseResult.Success(LegacyCSharpCheck.Met), second)
        assertEquals(listOf("""C:\Tools\stfu""", """C:\Tools\stfu"""), runtime.checked)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("READ"))), port.requirements(nobody))
    }

    /** BUG4 test 1: a folder entered in the settings is checked before it is saved, not the saved one. */
    @Test
    fun aGivenFolderIsCheckedNotTheSavedOne() {
        settings.save(LegacyCSharpSettings("""C:\Tools\stfu"""))
        runtime.answer = LegacyCSharpCheck.Met

        val checked = port.check(caller, """D:\alt stfu""")

        assertEquals(UseCaseResult.Success(LegacyCSharpCheck.Met), checked)
        assertEquals(listOf("""D:\alt stfu"""), runtime.checked)
    }

    /** BUG4 test 2: checking does not save; the saved folder stays until "Speichern". */
    @Test
    fun checkingAFolderDoesNotSaveIt() {
        settings.save(LegacyCSharpSettings("""C:\Tools\stfu"""))

        port.check(caller, """D:\alt stfu""")

        assertEquals(UseCaseResult.Success("""C:\Tools\stfu"""), port.folder(caller))
    }

    /** BUG4 test 3: the check runs the folder's DLLs, so it needs EDIT_SCRIPTS like saving the folder (CS3 P4). */
    @Test
    fun checkingAGivenFolderNeedsTheScriptPermission() {
        val denied = port.check(configurer, """D:\alt stfu""")

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("EDIT_SCRIPTS"))), denied)
        assertEquals(emptyList(), runtime.checked)
    }
}
