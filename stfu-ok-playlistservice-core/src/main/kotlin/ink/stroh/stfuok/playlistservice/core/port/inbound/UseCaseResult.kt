package ink.stroh.stfuok.playlistservice.core.port.inbound

/** Result of a use case of the playlist service. */
sealed interface UseCaseResult<out T> {
    data class Success<out T>(val value: T) : UseCaseResult<T>

    /** [detail] is for the log and the window; it never contains a token or the access key. */
    data class Failure(val code: ErrorCode, val detail: String) : UseCaseResult<Nothing>
}

/** Categories that the API (PS5) maps to its answers. Stable: never rename. */
enum class ResultCategory {
    INVALID_INPUT,
    NOT_FOUND,
    CONFLICT,
    AUTHORIZATION_REQUIRED,
    QUOTA,
    TEMPORARY_FAILURE,
}

/** Stable error codes: the name is the code and never changes. */
enum class ErrorCode(val category: ResultCategory) {
    INVALID_VIDEO(ResultCategory.INVALID_INPUT),
    INVALID_PLAYLIST(ResultCategory.INVALID_INPUT),
    CHANNEL_NOT_FOUND(ResultCategory.NOT_FOUND),
    TASK_NOT_FOUND(ResultCategory.NOT_FOUND),
    VERSION_CONFLICT(ResultCategory.CONFLICT),
    SIGN_IN_FAILED(ResultCategory.AUTHORIZATION_REQUIRED),
    QUOTA_EXCEEDED(ResultCategory.QUOTA),
    YOUTUBE_UNAVAILABLE(ResultCategory.TEMPORARY_FAILURE),
}
