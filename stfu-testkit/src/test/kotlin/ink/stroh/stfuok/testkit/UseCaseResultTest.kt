package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Message
import ink.stroh.stfuok.core.port.inbound.ResultCategory
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.Test
import kotlin.test.assertEquals

class UseCaseResultTest {

    @Test
    fun aFailureTakesCategoryAndMessageKeyFromItsErrorCode() {
        val result = UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("EDIT_SCRIPTS")))

        assertEquals(ResultCategory.PERMISSION_DENIED, result.category)
        assertEquals(Message("error.permissionDenied", listOf("EDIT_SCRIPTS")), result.error.message)
    }

    /** Codes and categories are a stable contract for later adapters (CLI exit codes, web clients): never rename them. */
    @Test
    fun categoriesAndErrorCodesAreStable() {
        assertEquals(
            listOf(
                "SUCCESS", "INVALID_INPUT", "NOT_FOUND", "NEEDS_ATTENTION", "AUTHORIZATION_REQUIRED",
                "PERMISSION_DENIED", "QUOTA", "TEMPORARY_FAILURE", "INTERNAL_ERROR",
            ),
            ResultCategory.entries.map { it.name },
        )
        assertEquals(
            listOf("PERMISSION_DENIED PERMISSION_DENIED error.permissionDenied"),
            ErrorCode.entries.map { "${it.name} ${it.category} ${it.messageKey}" },
        )
    }
}
