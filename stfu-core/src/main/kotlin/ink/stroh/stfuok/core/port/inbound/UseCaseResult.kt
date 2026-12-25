package ink.stroh.stfuok.core.port.inbound

/**
 * Categories of use case results, so that an adapter can map them (for
 * example to exit codes) later (spec/10 rule 5). PERMISSION_DENIED is for a
 * caller without the needed permission (spec/09 rule 9). CONFLICT is for a
 * change based on an outdated version (spec/09 rule 4). Stable: never rename.
 */
enum class ResultCategory {
    SUCCESS,
    INVALID_INPUT,
    NOT_FOUND,
    NEEDS_ATTENTION,
    AUTHORIZATION_REQUIRED,
    PERMISSION_DENIED,
    QUOTA,
    TEMPORARY_FAILURE,
    INTERNAL_ERROR,
    CONFLICT,
}

/** Stable error codes: the name is the code and never changes (spec/09 rule 8). */
enum class ErrorCode(val category: ResultCategory, val messageKey: String) {
    PERMISSION_DENIED(ResultCategory.PERMISSION_DENIED, "error.permissionDenied"),
    TEMPLATE_NOT_FOUND(ResultCategory.NOT_FOUND, "error.templateNotFound"),
    QUEUE_ENTRY_NOT_FOUND(ResultCategory.NOT_FOUND, "error.queueEntryNotFound"),
    VERSION_CONFLICT(ResultCategory.CONFLICT, "error.versionConflict"),
    COMMAND_NOT_ALLOWED(ResultCategory.INVALID_INPUT, "error.commandNotAllowed"),
    INVALID_PAGE(ResultCategory.INVALID_INPUT, "error.invalidPage"),
    ARCHIVE_ENTRY_NOT_FOUND(ResultCategory.NOT_FOUND, "error.archiveEntryNotFound"),
    WATCH_PATH_NOT_FOUND(ResultCategory.NOT_FOUND, "error.watchPathNotFound"),
    NO_ACTIVE_DIRECTORY(ResultCategory.INVALID_INPUT, "error.noActiveDirectory"),
    YOUTUBE_QUOTA_EXCEEDED(ResultCategory.QUOTA, "error.youtubeQuotaExceeded"),
    ACCOUNT_AUTHORIZATION_REQUIRED(ResultCategory.AUTHORIZATION_REQUIRED, "error.accountAuthorizationRequired"),
    PLAYLISTS_NOT_LOADED(ResultCategory.TEMPORARY_FAILURE, "error.playlistsNotLoaded"),
    DRAFT_NOT_FOUND(ResultCategory.NOT_FOUND, "error.draftNotFound"),
    NO_UPDATE(ResultCategory.NOT_FOUND, "error.noUpdate"),
    UPDATE_NOT_INSTALLABLE(ResultCategory.INVALID_INPUT, "error.updateNotInstallable"),
    UPLOADS_RUNNING(ResultCategory.CONFLICT, "error.uploadsRunning"),
    UPDATE_DOWNLOAD_FAILED(ResultCategory.TEMPORARY_FAILURE, "error.updateDownloadFailed"),
    UPDATE_VERIFICATION_FAILED(ResultCategory.NEEDS_ATTENTION, "error.updateVerificationFailed"),
    UPDATE_INSTALL_FAILED(ResultCategory.NEEDS_ATTENTION, "error.updateInstallFailed"),
    EXPORT_FAILED(ResultCategory.NEEDS_ATTENTION, "error.exportFailed"),

    /** PS7b P4: the credential store refused to keep a secret; the parameter is its reason. */
    CREDENTIAL_STORE_FAILED(ResultCategory.NEEDS_ATTENTION, "error.credentialStoreFailed"),
    GOOGLE_CLIENT_NOT_CONFIGURED(ResultCategory.NEEDS_ATTENTION, "error.googleClientNotConfigured"),
    SIGN_IN_NOT_STARTED(ResultCategory.TEMPORARY_FAILURE, "error.signInNotStarted"),
    ONLY_ONE_ACCOUNT(ResultCategory.INVALID_INPUT, "error.onlyOneAccount"),
    SIGN_IN_DENIED(ResultCategory.AUTHORIZATION_REQUIRED, "error.signInDenied"),
    SIGN_IN_CANCELLED(ResultCategory.AUTHORIZATION_REQUIRED, "error.signInCancelled"),
    NO_CHANNEL(ResultCategory.NEEDS_ATTENTION, "error.noChannel"),
    SIGN_IN_FAILED(ResultCategory.TEMPORARY_FAILURE, "error.signInFailed"),
    CATEGORIES_NOT_LOADED(ResultCategory.TEMPORARY_FAILURE, "error.categoriesNotLoaded"),
    LANGUAGES_NOT_LOADED(ResultCategory.TEMPORARY_FAILURE, "error.languagesNotLoaded"),
    END_COMMAND_MISSING(ResultCategory.INVALID_INPUT, "error.endCommandMissing"),
    END_SCRIPT_MISSING(ResultCategory.INVALID_INPUT, "error.endScriptMissing"),
    QUEUE_ENTRY_AT_START(ResultCategory.INVALID_INPUT, "error.queueEntryAtStart"),
    QUEUE_ENTRY_AT_END(ResultCategory.INVALID_INPUT, "error.queueEntryAtEnd"),
    INVALID_SETTING(ResultCategory.INVALID_INPUT, "error.invalidSetting"),
    WATCH_PATH_INVALID(ResultCategory.INVALID_INPUT, "error.watchPathInvalid"),
    WATCH_PATH_DUPLICATE(ResultCategory.INVALID_INPUT, "error.watchPathDuplicate"),
    MOVE_TARGET_MISSING(ResultCategory.INVALID_INPUT, "error.moveTargetMissing"),
    WATCH_PATH_AT_START(ResultCategory.INVALID_INPUT, "error.watchPathAtStart"),
    WATCH_PATH_AT_END(ResultCategory.INVALID_INPUT, "error.watchPathAtEnd"),
    INVALID_TEMPLATE(ResultCategory.INVALID_INPUT, "error.invalidTemplate"),
    TEMPLATE_AT_START(ResultCategory.INVALID_INPUT, "error.templateAtStart"),
    TEMPLATE_AT_END(ResultCategory.INVALID_INPUT, "error.templateAtEnd"),
}

/** A message key with parameters, translated by each adapter itself (spec/09 rule 6). */
data class Message(val key: String, val parameters: List<String> = emptyList())

data class UseCaseError(val code: ErrorCode, val parameters: List<String> = emptyList()) {
    val category: ResultCategory get() = code.category
    val message: Message get() = Message(code.messageKey, parameters)
}

/** Result of a use case: a value or an error with a stable code; never an exception carrying UI text (spec/09 rule 8). */
sealed interface UseCaseResult<out T> {
    val category: ResultCategory

    data class Success<out T>(val value: T) : UseCaseResult<T> {
        override val category get() = ResultCategory.SUCCESS
    }

    data class Failure(val error: UseCaseError) : UseCaseResult<Nothing> {
        override val category get() = error.category
    }
}
