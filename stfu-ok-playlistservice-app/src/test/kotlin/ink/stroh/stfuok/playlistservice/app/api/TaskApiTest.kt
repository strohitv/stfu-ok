package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.CoreTestConfiguration
import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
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
import org.springframework.test.web.servlet.put

/** PS5 test 21 (P11, DEC Q285, Q286): the task use cases through the API. */
@WebMvcTest(TaskController::class)
// Each test starts with empty fakes and a new key.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Import(ApiTestConfiguration::class, CoreTestConfiguration::class)
class TaskApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val youTube: FakeYouTube,
    @Autowired private val channels: ChannelPort,
    @Autowired accessKey: AccessKey,
) {
    private val bearer = "Bearer ${ApiTestConfiguration.keyOf(accessKey)}"

    private fun channel(): Long {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Mein Kanal", "1//refresh"))
        val linked = channels.link(LinkRequest("c", "v", "http://127.0.0.1:1/")) as UseCaseResult.Success
        return linked.value.id.value
    }

    private fun create(channel: Long, video: String, dueAt: String): Long {
        val answer = mvc.post("/api/v1/tasks") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"channel":$channel,"video":"$video","playlist":"PLaaaaaaaaaaaa","dueAt":"$dueAt"}"""
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return Regex("\"id\"\\s*:\\s*(\\d+)").find(answer)!!.groupValues[1].toLong()
    }

    @Test
    fun `a task is created for a video and a playlist given as links`() {
        val channel = channel()

        mvc.post("/api/v1/tasks") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"channel":$channel,"video":"https://youtu.be/video000001","playlist":"PLaaaaaaaaaaaa","dueAt":"2026-12-24T12:00:00Z"}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.videoId") { value("video000001") }
            jsonPath("$.playlistId") { value("PLaaaaaaaaaaaa") }
            jsonPath("$.dueAt") { value("2026-12-24T12:00:00Z") }
            jsonPath("$.state") { value("OPEN") }
            jsonPath("$.version") { value(1) }
        }
    }

    @Test
    fun `the list takes every filter as a query parameter`() {
        val channel = channel()
        val first = create(channel, "video000001", "2026-12-24T12:00:00Z")
        create(channel, "video000002", "2026-12-25T12:00:00Z")

        mvc.get("/api/v1/tasks?channel=$channel&state=OPEN&state=FAILED&from=2026-12-24T00:00:00Z&to=2026-12-24T23:00:00Z&id=$first&id=999") {
            header("Authorization", bearer)
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].id") { value(first) }
        }
        mvc.get("/api/v1/tasks?changedAfter=2026-12-24T10:00:00Z") { header("Authorization", bearer) }.andExpect { jsonPath("$.length()") { value(0) } }
        mvc.get("/api/v1/tasks?text=nothing") { header("Authorization", bearer) }.andExpect { jsonPath("$.length()") { value(0) } }
        mvc.get("/api/v1/tasks") { header("Authorization", bearer) }.andExpect { jsonPath("$.length()") { value(2) } }
    }

    @Test
    fun `an edit changes the task and starts it again`() {
        val id = create(channel(), "video000001", "2026-12-24T12:00:00Z")

        mvc.put("/api/v1/tasks/$id") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"version":1,"video":"video000002","playlist":"PLbbbbbbbbbbbb","dueAt":null}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.videoId") { value("video000002") }
            jsonPath("$.version") { value(2) }
            jsonPath("$.dueAt") { value("2026-12-24T10:00:00Z") }
        }
    }

    @Test
    fun `a retry makes the task open again`() {
        val id = create(channel(), "video000001", "2026-12-24T12:00:00Z")

        mvc.post("/api/v1/tasks/$id/retry") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"version":1}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.state") { value("OPEN") }
            jsonPath("$.version") { value(2) }
        }
    }

    @Test
    fun `a task is deleted with its version, all tasks of a channel at once`() {
        val channel = channel()
        val id = create(channel, "video000001", "2026-12-24T12:00:00Z")
        create(channel, "video000002", "2026-12-24T12:00:00Z")
        create(channel, "video000003", "2026-12-24T12:00:00Z")

        mvc.delete("/api/v1/tasks/$id?version=1") { header("Authorization", bearer) }.andExpect { status { isNoContent() } }
        mvc.get("/api/v1/tasks") { header("Authorization", bearer) }.andExpect { jsonPath("$.length()") { value(2) } }
        mvc.delete("/api/v1/channels/$channel/tasks") { header("Authorization", bearer) }.andExpect { status { isNoContent() } }
        mvc.get("/api/v1/tasks") { header("Authorization", bearer) }.andExpect { jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `an old version is 409, an unknown task 404 and an invalid video 400`() {
        val channel = channel()
        val id = create(channel, "video000001", "2026-12-24T12:00:00Z")

        mvc.delete("/api/v1/tasks/$id?version=7") { header("Authorization", bearer) }.andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("VERSION_CONFLICT") }
        }
        mvc.post("/api/v1/tasks/999/retry") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"version":1}"""
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("TASK_NOT_FOUND") }
        }
        mvc.post("/api/v1/tasks") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"channel":$channel,"video":"no video","playlist":"PLaaaaaaaaaaaa"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_VIDEO") }
            jsonPath("$.category") { value("INVALID_INPUT") }
        }
    }

}
