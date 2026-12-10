package ink.stroh.stfuok.adapter.youtube

/** The result of a Google API call made with a stored token (spec/05 "Authorization", "Errors"). */
sealed interface GoogleCall<out T> {
    data class Done<out T>(val value: T) : GoogleCall<T>

    /** No token, or Google refused it (expired or revoked): the user must sign in again; [reason] is for the log. */
    data class AuthorizationRequired(val reason: String) : GoogleCall<Nothing>

    /** The network failed or timed out; worth trying again later. [reason] is for the log. */
    data class Temporary(val reason: String) : GoogleCall<Nothing>
}
