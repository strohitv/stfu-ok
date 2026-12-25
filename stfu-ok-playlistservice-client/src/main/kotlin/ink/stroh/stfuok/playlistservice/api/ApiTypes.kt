package ink.stroh.stfuok.playlistservice.api

import java.time.Instant

/** The versioned API (DEC Q275), shared by the service and its clients (DEC Q292, PS6 P1). */
object Api {
    const val BASE = "/api/v1"

    /** Rises only with a change clients must know about (DEC Q295). */
    const val VERSION = 1

    /** The one scope a channel sign-in asks for (DEC Q279, Q280). */
    const val YOUTUBE_SCOPE = "https://www.googleapis.com/auth/youtube"
}

/**
 * The answer of GET /api/v1/sign-in (PS7a P3): the OAuth client id the service redeems codes with (not secret) and
 * the scope; the window signs in with them on the desktop (DEC Q279).
 */
data class SignInJson(val clientId: String, val scope: String)

/** The answer of GET /api/v1/version. */
data class VersionJson(val version: String, val apiVersion: Int)

/** Every error answer of the API: a stable [code], its [category] and a [detail] for people (PS5 P11). */
data class ErrorJson(val code: String, val category: String, val detail: String)

/** What the window sends after the user signed in (DEC Q279); the code and the verifier are never logged. */
data class LinkJson(val code: String, val codeVerifier: String, val redirectUri: String) {
    override fun toString() = "LinkJson(redirectUri=$redirectUri)"
}

data class ChannelJson(val id: Long, val title: String, val youTubeChannelId: String, val needsSignIn: Boolean)

data class PlaylistJson(val id: String, val title: String)

/** A task with every field the core keeps; times as ISO-8601 UTC, states and codes by name (PS5 P11). */
data class TaskJson(
    val id: Long,
    val channel: Long,
    val videoId: String,
    val playlistId: String,
    val dueAt: Instant,
    val state: String,
    val attempts: Int,
    val version: Long,
    val changedAt: Instant,
    val videoTitle: String?,
    val playlistTitle: String?,
    val lastError: TaskErrorJson?,
    val notPublicSince: Instant?,
    val temporaryFailures: Int,
    val failingSince: Instant?,
)

data class TaskErrorJson(val code: String, val detail: String)

/** A new task: the video and the playlist as an id or a link; no time means now. */
data class TaskCreateJson(val channel: Long, val video: String, val playlist: String, val dueAt: Instant? = null)

/** A user's change of the task of [version]; it starts again (DEC Q286). */
data class TaskEditJson(val version: Long, val video: String, val playlist: String, val dueAt: Instant? = null)

/** The version of the task a user saw (PS2 P5). */
data class TaskVersionJson(val version: Long)

/** The settings that change while running; "overridden": a start argument or environment variable wins at the next start. */
data class SettingsJson(val logLevel: String, val logLevelOverridden: Boolean, val setupQuestion: String, val setupQuestionOverridden: Boolean)

/** A change; a missing field stays as it is. */
data class SettingsChangeJson(val logLevel: String? = null, val setupQuestion: String? = null)

/** The new key, answered once to the caller who still had the old one (over TLS). */
data class AccessKeyJson(val accessKey: String) {
    override fun toString() = "AccessKeyJson"
}
