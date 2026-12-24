package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.VersionJson

/**
 * PS6 P2: the client port of the playlist service, one operation per API call (PS5 P11). Calls block, so callers use
 * worker threads (never the JavaFX thread); implementations are thread-safe and never throw.
 */
interface PlaylistServiceClient {
    /** GET /version, the one call without the access key. */
    fun version(): ClientResult<VersionJson>

    /** The channels the service holds a sign-in for. */
    fun channels(): ClientResult<List<ChannelJson>>
}

/** The outcome of a call. */
sealed interface ClientResult<out T> {
    data class Success<out T>(val value: T) : ClientResult<T>

    data class Failure(val error: ClientError) : ClientResult<Nothing>
}

/** Why a call failed (PS6 P2). */
sealed interface ClientError {
    /** The address is none the client may use (PS6 P4); no request was made. */
    data class InvalidAddress(val address: String) : ClientError

    /** The service could not be reached or the connection broke; [reason] is for the log. */
    data class Unreachable(val reason: String) : ClientError

    /**
     * Neither the system trusts the certificate nor was a fingerprint remembered: the caller shows [fingerprint] and,
     * when the user accepts it, connects again with it (trust on first use, DEC Q277).
     */
    data class UnknownCertificate(val fingerprint: String, val subject: String) : ClientError

    /** The service presents another certificate than the remembered one: refused, the caller warns (DEC Q277). */
    data class CertificateChanged(val remembered: String, val presented: String) : ClientError

    /** The service speaks another API version than this client ("Version des Playlistservice passt nicht", DEC Q295). */
    data class IncompatibleVersion(val serviceVersion: String, val serviceApiVersion: Int, val clientApiVersion: Int) : ClientError

    /** The service refused the access key (401, DEC Q278): it is wrong or was renewed. */
    data object AccessDenied : ClientError

    /** An answer that is not what the API gives: another status, a redirect (never followed) or a body that does not fit. */
    data class UnexpectedAnswer(val status: Int, val reason: String) : ClientError
}
