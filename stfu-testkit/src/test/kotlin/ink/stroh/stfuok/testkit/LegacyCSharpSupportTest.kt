package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.LegacyCSharpSupport
import ink.stroh.stfuok.core.application.PermissionEnforcement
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
    private val port = PermissionEnforcement.protect(LegacyCSharpSupportPort::class.java, LegacyCSharpSupport(settings))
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
}
