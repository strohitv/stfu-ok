package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.CoreTestConfiguration
import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals

/** PS5 test 20 (P11): link, list, playlists and unlink of channels. */
@WebMvcTest(ChannelController::class)
// Each test starts with empty fakes and a new key.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Import(ApiTestConfiguration::class, CoreTestConfiguration::class)
class ChannelApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val youTube: FakeYouTube,
    @Autowired accessKey: AccessKey,
) {
    private val bearer = "Bearer ${ApiTestConfiguration.keyOf(accessKey)}"

    private fun link(): Long {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Mein Kanal", "1//refresh"))
        val answer = mvc.post("/api/v1/channels") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"code":"code-1","codeVerifier":"verifier-1","redirectUri":"http://127.0.0.1:50123/"}"""
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return Regex("\"id\"\\s*:\\s*(\\d+)").find(answer)!!.groupValues[1].toLong()
    }

    @Test
    fun `a link redeems the window's sign-in and answers the channel`() {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Mein Kanal", "1//refresh"))

        mvc.post("/api/v1/channels") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"code":"code-1","codeVerifier":"verifier-1","redirectUri":"http://127.0.0.1:50123/"}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.title") { value("Mein Kanal") }
            jsonPath("$.youTubeChannelId") { value("UC-1") }
            jsonPath("$.needsSignIn") { value(false) }
        }

        assertEquals(listOf(LinkRequest("code-1", "verifier-1", "http://127.0.0.1:50123/")), youTube.linkRequests)
    }
    @Test
    fun `the linked channels are listed`() {
        val id = link()

        mvc.get("/api/v1/channels") { header("Authorization", bearer) }.andExpect {
            status { isOk() }
            jsonPath("$[0].id") { value(id) }
            jsonPath("$[0].title") { value("Mein Kanal") }
        }
    }

    @Test
    fun `the playlists of a channel come from youtube`() {
        val id = link()
        youTube.playlists[ChannelId(id)] = YouTubeResult.Ok(listOf(PlaylistInfo("PLaaaaaaaaaaaa", "Folgen")))

        mvc.get("/api/v1/channels/$id/playlists") { header("Authorization", bearer) }.andExpect {
            status { isOk() }
            jsonPath("$[0].id") { value("PLaaaaaaaaaaaa") }
            jsonPath("$[0].title") { value("Folgen") }
        }
    }

    @Test
    fun `an unlinked channel is gone`() {
        val id = link()

        mvc.delete("/api/v1/channels/$id") { header("Authorization", bearer) }.andExpect { status { isNoContent() } }

        mvc.get("/api/v1/channels") { header("Authorization", bearer) }.andExpect { jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `a failed sign-in is 422 SIGN_IN_FAILED and an unknown channel 404 CHANNEL_NOT_FOUND`() {
        youTube.linkAnswer = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "Google refused the sign-in code: invalid_grant")

        mvc.post("/api/v1/channels") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"code":"code-1","codeVerifier":"verifier-1","redirectUri":"http://127.0.0.1:50123/"}"""
        }.andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.code") { value("SIGN_IN_FAILED") }
            jsonPath("$.category") { value("AUTHORIZATION_REQUIRED") }
        }
        mvc.get("/api/v1/channels/99/playlists") { header("Authorization", bearer) }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("CHANNEL_NOT_FOUND") }
        }
        mvc.delete("/api/v1/channels/99") { header("Authorization", bearer) }.andExpect { status { isNotFound() } }
    }


    /** PS5 test 23 (P11): an exhausted quota and an unavailable YouTube are 503 with their codes. */
    @Test
    fun `quota and temporary youtube failures are 503 with their codes`() {
        val id = link()
        youTube.playlists[ChannelId(id)] = YouTubeResult.Failed(YouTubeResult.Kind.QUOTA, "403 quotaExceeded: quota")
        mvc.get("/api/v1/channels/$id/playlists") { header("Authorization", bearer) }.andExpect {
            status { isServiceUnavailable() }
            jsonPath("$.code") { value("QUOTA_EXCEEDED") }
            jsonPath("$.category") { value("QUOTA") }
        }

        youTube.playlists[ChannelId(id)] = YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "503 backendError: later")
        mvc.get("/api/v1/channels/$id/playlists") { header("Authorization", bearer) }.andExpect {
            status { isServiceUnavailable() }
            jsonPath("$.code") { value("YOUTUBE_UNAVAILABLE") }
            jsonPath("$.category") { value("TEMPORARY_FAILURE") }
        }
    }
}
