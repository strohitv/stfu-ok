package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import kotlin.test.assertFalse

/** A controller that fails unexpectedly, for test 24. */
@RestController
class FailingController {
    @GetMapping("/api/v1/boom")
    fun boom(): String = error("geheimer Zustand")
}

/** PS5 test 24 (P11): malformed requests, unknown paths and unexpected failures get JSON errors. */
@WebMvcTest(TaskController::class, FailingController::class)
@Import(ApiTestConfiguration::class, CoreTestConfiguration::class)
class ApiErrorsTest(@Autowired private val mvc: MockMvc, @Autowired accessKey: AccessKey) {
    private val bearer = "Bearer ${ApiTestConfiguration.keyOf(accessKey)}"

    @Test
    fun `bad json and a missing field are 400 INVALID_REQUEST`() {
        listOf("{", """{"channel":1,"playlist":"PLaaaaaaaaaaaa"}""", """{"channel":"eins","video":"v","playlist":"p"}""").forEach { body ->
            mvc.post("/api/v1/tasks") {
                header("Authorization", bearer)
                contentType = MediaType.APPLICATION_JSON
                content = body
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_REQUEST") }
                jsonPath("$.category") { value("INVALID_INPUT") }
            }
        }
    }

    @Test
    fun `a bad instant, state, id or missing version are 400 INVALID_REQUEST`() {
        listOf("/api/v1/tasks?from=gestern", "/api/v1/tasks?state=MAYBE", "/api/v1/tasks?channel=eins").forEach { path ->
            mvc.get(path) { header("Authorization", bearer) }.andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_REQUEST") }
            }
        }
        mvc.delete("/api/v1/tasks/abc?version=1") { header("Authorization", bearer) }.andExpect { status { isBadRequest() } }
        mvc.delete("/api/v1/tasks/1") { header("Authorization", bearer) }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_REQUEST") }
        }
    }

    @Test
    fun `an unknown path is 404 NOT_FOUND`() {
        mvc.get("/api/v1/unknown") { header("Authorization", bearer) }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("NOT_FOUND") }
        }
    }

    @Test
    fun `an unexpected exception is 500 INTERNAL without its text or a stack trace`() {
        val body = mvc.get("/api/v1/boom") { header("Authorization", bearer) }.andExpect {
            status { isInternalServerError() }
            jsonPath("$.code") { value("INTERNAL") }
        }.andReturn().response.contentAsString

        assertFalse("geheimer Zustand" in body || "Exception" in body || "at ink." in body, body)
    }


    @Test
    fun `a wrong method or media type keeps its status as INVALID_REQUEST`() {
        mvc.put("/api/v1/tasks") { header("Authorization", bearer) }.andExpect {
            status { isMethodNotAllowed() }
            jsonPath("$.code") { value("INVALID_REQUEST") }
        }
        mvc.post("/api/v1/tasks") {
            header("Authorization", bearer)
            contentType = MediaType.TEXT_PLAIN
            content = "text"
        }.andExpect {
            status { isUnsupportedMediaType() }
            jsonPath("$.code") { value("INVALID_REQUEST") }
        }
    }
}
