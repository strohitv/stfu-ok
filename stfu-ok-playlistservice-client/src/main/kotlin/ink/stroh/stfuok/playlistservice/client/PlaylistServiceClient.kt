package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.api.SettingsJson
import ink.stroh.stfuok.playlistservice.api.SignInJson
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.api.VersionJson
import java.time.Instant

/**
 * PS6 P2: the client port of the playlist service, one operation per API call (PS5 P11). Calls block, so callers use
 * worker threads (never the JavaFX thread); implementations are thread-safe and never throw.
 */
interface PlaylistServiceClient {
    /** GET /version, the one call without the access key. */
    fun version(): ClientResult<VersionJson>

    /** "Verbindung testen" (PS7b): always the version check, then a call with the access key. */
    fun testConnection(): ClientResult<Connected>

    /** The channels the service holds a sign-in for. */
    fun channels(): ClientResult<List<ChannelJson>>

    /** The client id and scope for the sign-in on the desktop: the client the service redeems codes with (PS7a P3). */
    fun signInData(): ClientResult<SignInJson>

    /** Links the channel the user signed in to on this computer (DEC Q279); a refused code gives SIGN_IN_FAILED. */
    fun link(signIn: LinkJson): ClientResult<ChannelJson>

    /** Removes [channel], its sign-in and its tasks. */
    fun unlink(channel: Long): ClientResult<Unit>

    /** The playlists of [channel], read from YouTube by the service (DEC Q287). */
    fun playlists(channel: Long): ClientResult<List<PlaylistJson>>

    /** The tasks [filter] selects; every set field narrows the result (DEC Q287). */
    fun tasks(filter: TaskQuery = TaskQuery()): ClientResult<List<TaskJson>>

    /** A new task; the video and the playlist as an id or a link, no time means now. */
    fun createTask(task: TaskCreateJson): ClientResult<TaskJson>

    /** A user's change of the task of [TaskEditJson.version]; the task starts again (DEC Q286). */
    fun editTask(id: Long, edit: TaskEditJson): ClientResult<TaskJson>

    /** "Erneut versuchen" for the task of [version] (DEC Q286). */
    fun retryTask(id: Long, version: Long): ClientResult<TaskJson>

    /** Deletes the task of [version]; a stale version gives VERSION_CONFLICT. */
    fun deleteTask(id: Long, version: Long): ClientResult<Unit>

    /** "Alle löschen": every task of [channel] (DEC Q285). */
    fun deleteAllTasks(channel: Long): ClientResult<Unit>

    /** The settings that change while running (DEC Q309). */
    fun settings(): ClientResult<SettingsJson>

    /** Changes them at once; a missing field stays; an invalid value gives INVALID_REQUEST and changes nothing. */
    fun changeSettings(change: SettingsChangeJson): ClientResult<SettingsJson>

    /** A new access key (DEC Q278): answered once, used by this client from then on; the caller stores it. */
    fun renewAccessKey(): ClientResult<String>

    /** PS7c item 19 (DEC Q315 a): POST /stop; the service ends gracefully after its answer. */
    fun stop(): ClientResult<Unit>
}

/** The task filter of GET /tasks (PS5 P11): [states] by name (OPEN, DONE, FAILED); every set field narrows the result. */
data class TaskQuery(
    val channel: Long? = null,
    val states: List<String> = emptyList(),
    val text: String? = null,
    val from: Instant? = null,
    val to: Instant? = null,
    val ids: List<Long> = emptyList(),
    val changedAfter: Instant? = null,
)

/** A working connection: the service's [version] (the same as stfu-ok's, DEC Q295) and how its certificate is trusted. */
data class Connected(val version: String, val apiVersion: Int, val trust: ServiceTrust)

/** How the client trusted the service's certificate (PS6 P5). */
sealed interface ServiceTrust {
    /** The system trusts it, for example Let's Encrypt (DEC Q307). */
    data object System : ServiceTrust

    /** By the fingerprint the user accepted on first use (DEC Q277). */
    data class Fingerprint(val fingerprint: String) : ServiceTrust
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

    /** Any other error answer {code, category, detail} of the API (PS5 P11), codes passed on unchanged. */
    data class ServiceError(val status: Int, val code: String, val category: String, val detail: String) : ClientError

    /** The service refused the access key (401, DEC Q278): it is wrong or was renewed. */
    data object AccessDenied : ClientError

    /** An answer that is not what the API gives: another status, a redirect (never followed) or a body that does not fit. */
    data class UnexpectedAnswer(val status: Int, val reason: String) : ClientError
}
