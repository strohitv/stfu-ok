package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.CoreTestConfiguration
import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
import ink.stroh.stfuok.playlistservice.testkit.ManualScheduler
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.time.Duration
import kotlin.test.assertTrue

/** PS5 test 22 (P11): a task's JSON has every field the core keeps; empty ones are null. */
@WebMvcTest(TaskController::class)
// Each test starts with empty fakes and a new key.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Import(ApiTestConfiguration::class, CoreTestConfiguration::class)
class TaskJsonApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val youTube: FakeYouTube,
    @Autowired private val channels: ChannelPort,
    @Autowired private val tasks: TaskPort,
    @Autowired private val scheduler: ManualScheduler,
    @Autowired accessKey: AccessKey,
) {
    private val bearer = "Bearer ${ApiTestConfiguration.keyOf(accessKey)}"

    @Test
    fun `a task after a temporary youtube failure shows its error, counters and times`() {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Mein Kanal", "1//refresh"))
        val channel = (channels.link(LinkRequest("c", "v", "http://127.0.0.1:1/")) as UseCaseResult.Success).value.id
        tasks.create(TaskInput(ChannelId(channel.value), "video000001", "PLaaaaaaaaaaaa"))
        youTube.outage = YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "503 backendError: try later")
        scheduler.advance(Duration.ZERO)

        val json = mvc.get("/api/v1/tasks") { header("Authorization", bearer) }.andExpect {
            status { isOk() }
            jsonPath("$[0].channel") { value(channel.value) }
            jsonPath("$[0].videoId") { value("video000001") }
            jsonPath("$[0].playlistId") { value("PLaaaaaaaaaaaa") }
            jsonPath("$[0].state") { value("OPEN") }
            jsonPath("$[0].attempts") { value(1) }
            jsonPath("$[0].version") { value(1) }
            jsonPath("$[0].changedAt") { value("2026-12-24T10:00:00Z") }
            jsonPath("$[0].dueAt") { value("2026-12-24T10:01:00Z") }
            jsonPath("$[0].lastError.code") { value("YOUTUBE_UNAVAILABLE") }
            jsonPath("$[0].lastError.detail") { value("503 backendError: try later") }
            jsonPath("$[0].temporaryFailures") { value(1) }
            jsonPath("$[0].failingSince") { value("2026-12-24T10:00:00Z") }
        }.andReturn().response.contentAsString

        listOf("videoTitle", "playlistTitle", "notPublicSince").forEach { field ->
            assertTrue(Regex("\"$field\"\\s*:\\s*null").containsMatchIn(json), "$field in $json")
        }
    }
}
