package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.adapter.youtube.FakeServiceGoogle.Companion.error
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult.Kind
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

/** PS4 test 13: every failure is temporary, quota, permanent or revoked (P6, DEC Q283), on a read and on an add. */
class GoogleYouTubeFailureTest {
    private val google = FakeServiceGoogle()
    private val tokens = InMemoryTokenStore().also { it.save(CHANNEL, "1//refresh-1") }
    private val youTube = GoogleYouTube(ServiceGoogleClient("id-1", "secret-1"), tokens, google, MutableClock())

    /** A scripted failure: answers of the token endpoint and of YouTube, and the kind it must give. */
    class Case(val name: String, val kind: Kind, val token: List<Pair<Int, String>> = emptyList(), val api: List<Pair<Int, String>> = emptyList()) {
        override fun toString() = name
    }

    @ParameterizedTest(name = "{0} on {1}")
    @MethodSource("cases")
    fun `the failure has the right kind`(case: Case, call: String) {
        google.tokenAnswers += case.token
        google.answers += case.api

        val failure = assertIs<YouTubeResult.Failed>(CALLS.getValue(call)(youTube), case.name)

        assertEquals(case.kind, failure.kind, failure.reason)
    }

    /** PS4 test 14 (P7): no failure text holds a token or the client secret. */
    @ParameterizedTest(name = "{0} on {1}")
    @MethodSource("cases")
    fun `the failure text holds no secret`(case: Case, call: String) {
        google.tokenAnswers += case.token
        google.answers += case.api

        val reason = assertIs<YouTubeResult.Failed>(CALLS.getValue(call)(youTube), case.name).reason

        (google.accessTokens + listOf("1//refresh-1", "secret-1")).forEach { secret -> assertFalse(secret in reason, reason) }
    }

    companion object {
        private val CHANNEL = ChannelId(7)

        private val CALLS: Map<String, (YouTubePort) -> YouTubeResult<*>> = mapOf(
            "video" to { it.video(CHANNEL, "video000001") },
            "add" to { it.add(CHANNEL, "PLaaaaaaaaaaaa", "video000001") },
        )

        private val CASES = listOf(
            Case("a dropped connection", Kind.TEMPORARY, api = listOf(0 to "")),
            Case("500", Kind.TEMPORARY, api = listOf(error(500, "backendError"))),
            Case("503", Kind.TEMPORARY, api = listOf(error(503, "serviceUnavailable"))),
            Case("429", Kind.TEMPORARY, api = listOf(error(429, "rateLimitExceeded"))),
            Case("409 aborted", Kind.TEMPORARY, api = listOf(error(409, "SERVICE_UNAVAILABLE"))),
            Case("403 rateLimitExceeded", Kind.TEMPORARY, api = listOf(error(403, "rateLimitExceeded"))),
            Case("403 userRateLimitExceeded", Kind.TEMPORARY, api = listOf(error(403, "userRateLimitExceeded"))),
            Case("403 quotaExceeded", Kind.QUOTA, api = listOf(error(403, "quotaExceeded"))),
            Case("403 dailyLimitExceeded", Kind.QUOTA, api = listOf(error(403, "dailyLimitExceeded"))),
            Case("401", Kind.REVOKED, api = listOf(error(401, "authError"), error(401, "authError"))),
            Case("token endpoint invalid_grant", Kind.REVOKED, token = listOf(400 to """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}""")),
            Case("400", Kind.PERMANENT, api = listOf(error(400, "invalidValue"))),
            Case("403 forbidden", Kind.PERMANENT, api = listOf(error(403, "forbidden"))),
            Case("404 videoNotFound", Kind.PERMANENT, api = listOf(error(404, "videoNotFound"))),
            Case("404 playlistNotFound", Kind.PERMANENT, api = listOf(error(404, "playlistNotFound"))),
            Case("403 playlist full", Kind.PERMANENT, api = listOf(error(403, "playlistContainsMaximumNumOfVideos"))),
            Case("token endpoint 500", Kind.TEMPORARY, token = listOf(500 to """{"error":"internal_failure"}""")),
        )

        @JvmStatic
        fun cases(): List<Arguments> = CASES.flatMap { case -> CALLS.keys.map { Arguments.of(case, it) } }
    }
}
