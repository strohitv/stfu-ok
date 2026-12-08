package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.RequiresPermission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PermissionEnforcementTest {

    interface ScriptPort {
        @RequiresPermission(Permission.EDIT_SCRIPTS)
        fun editScript(caller: CallerContext, text: String): UseCaseResult<String>
    }

    class ScriptUseCase : ScriptPort {
        val edited = mutableListOf<String>()

        override fun editScript(caller: CallerContext, text: String): UseCaseResult<String> {
            edited += text
            return UseCaseResult.Success(text)
        }
    }

    interface UntaggedPort {
        fun forgotten(caller: CallerContext): UseCaseResult<Unit>
    }

    private val useCase = ScriptUseCase()
    private val port = PermissionEnforcement.protect(ScriptPort::class.java, useCase)

    @Test
    fun aCallerWithoutThePermissionIsDeniedAndTheUseCaseDoesNotRun() {
        val webClient = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        val result = port.editScript(webClient, "println()")

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("EDIT_SCRIPTS"))), result)
        assertEquals(emptyList(), useCase.edited)
    }

    @Test
    fun aCallerWithThePermissionReachesTheUseCase() {
        val cli = CallerContext(CallerKind.LOCAL_CLI, setOf(Permission.EDIT_SCRIPTS))

        val result = port.editScript(cli, "println()")

        assertEquals(UseCaseResult.Success("println()"), result)
        assertEquals(listOf("println()"), useCase.edited)
    }

    @Test
    fun aPortMethodWithoutPermissionTagIsRejectedWhenWiring() {
        val untagged = object : UntaggedPort {
            override fun forgotten(caller: CallerContext) = UseCaseResult.Success(Unit)
        }

        val error = assertFailsWith<IllegalArgumentException> { PermissionEnforcement.protect(UntaggedPort::class.java, untagged) }

        assertTrue("forgotten" in error.message.orEmpty(), error.message)
    }

    @Test
    fun objectMethodsOfTheProtectedPortReachTheUseCase() {
        assertEquals(useCase.toString(), port.toString())
        assertEquals(useCase.hashCode(), port.hashCode())
    }

    @Test
    fun theLocalDesktopCallerHasEveryPermission() {
        assertEquals(Permission.entries.toSet(), CallerContext.LOCAL_DESKTOP.permissions)
        assertEquals(CallerKind.LOCAL_DESKTOP, CallerContext.LOCAL_DESKTOP.kind)
    }
}
