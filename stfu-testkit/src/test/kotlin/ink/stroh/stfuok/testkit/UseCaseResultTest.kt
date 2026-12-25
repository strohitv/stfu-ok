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
                "PERMISSION_DENIED", "QUOTA", "TEMPORARY_FAILURE", "INTERNAL_ERROR", "CONFLICT",
            ),
            ResultCategory.entries.map { it.name },
        )
        assertEquals(
            listOf(
                "PERMISSION_DENIED PERMISSION_DENIED error.permissionDenied",
                "TEMPLATE_NOT_FOUND NOT_FOUND error.templateNotFound",
                "QUEUE_ENTRY_NOT_FOUND NOT_FOUND error.queueEntryNotFound",
                "VERSION_CONFLICT CONFLICT error.versionConflict",
                "COMMAND_NOT_ALLOWED INVALID_INPUT error.commandNotAllowed",
                "INVALID_PAGE INVALID_INPUT error.invalidPage",
                "ARCHIVE_ENTRY_NOT_FOUND NOT_FOUND error.archiveEntryNotFound",
                "WATCH_PATH_NOT_FOUND NOT_FOUND error.watchPathNotFound",
                "NO_ACTIVE_DIRECTORY INVALID_INPUT error.noActiveDirectory",
                "YOUTUBE_QUOTA_EXCEEDED QUOTA error.youtubeQuotaExceeded",
                "ACCOUNT_AUTHORIZATION_REQUIRED AUTHORIZATION_REQUIRED error.accountAuthorizationRequired",
                "PLAYLISTS_NOT_LOADED TEMPORARY_FAILURE error.playlistsNotLoaded",
                "DRAFT_NOT_FOUND NOT_FOUND error.draftNotFound",
                "NO_UPDATE NOT_FOUND error.noUpdate",
                "UPDATE_NOT_INSTALLABLE INVALID_INPUT error.updateNotInstallable",
                "UPLOADS_RUNNING CONFLICT error.uploadsRunning",
                "UPDATE_DOWNLOAD_FAILED TEMPORARY_FAILURE error.updateDownloadFailed",
                "UPDATE_VERIFICATION_FAILED NEEDS_ATTENTION error.updateVerificationFailed",
                "UPDATE_INSTALL_FAILED NEEDS_ATTENTION error.updateInstallFailed",
                "EXPORT_FAILED NEEDS_ATTENTION error.exportFailed",
                "CREDENTIAL_STORE_FAILED NEEDS_ATTENTION error.credentialStoreFailed",
                "GOOGLE_CLIENT_NOT_CONFIGURED NEEDS_ATTENTION error.googleClientNotConfigured",
                "SIGN_IN_NOT_STARTED TEMPORARY_FAILURE error.signInNotStarted",
                "ONLY_ONE_ACCOUNT INVALID_INPUT error.onlyOneAccount",
                "SIGN_IN_DENIED AUTHORIZATION_REQUIRED error.signInDenied",
                "SIGN_IN_CANCELLED AUTHORIZATION_REQUIRED error.signInCancelled",
                "NO_CHANNEL NEEDS_ATTENTION error.noChannel",
                "SIGN_IN_FAILED TEMPORARY_FAILURE error.signInFailed",
                "CATEGORIES_NOT_LOADED TEMPORARY_FAILURE error.categoriesNotLoaded",
                "LANGUAGES_NOT_LOADED TEMPORARY_FAILURE error.languagesNotLoaded",
                "END_COMMAND_MISSING INVALID_INPUT error.endCommandMissing",
                "END_SCRIPT_MISSING INVALID_INPUT error.endScriptMissing",
                "QUEUE_ENTRY_AT_START INVALID_INPUT error.queueEntryAtStart",
                "QUEUE_ENTRY_AT_END INVALID_INPUT error.queueEntryAtEnd",
                "INVALID_SETTING INVALID_INPUT error.invalidSetting",
                "WATCH_PATH_INVALID INVALID_INPUT error.watchPathInvalid",
                "WATCH_PATH_DUPLICATE INVALID_INPUT error.watchPathDuplicate",
                "MOVE_TARGET_MISSING INVALID_INPUT error.moveTargetMissing",
                "WATCH_PATH_AT_START INVALID_INPUT error.watchPathAtStart",
                "WATCH_PATH_AT_END INVALID_INPUT error.watchPathAtEnd",
                "INVALID_TEMPLATE INVALID_INPUT error.invalidTemplate",
                "TEMPLATE_AT_START INVALID_INPUT error.templateAtStart",
                "TEMPLATE_AT_END INVALID_INPUT error.templateAtEnd",
            ),
            ErrorCode.entries.map { "${it.name} ${it.category} ${it.messageKey}" },
        )
    }
}
