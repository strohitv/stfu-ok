package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

/** PS5 test 17 (P7, DEC Q278): every /api/v1 call but the version needs the access key. */
@WebMvcTest(VersionController::class)
@Import(ApiTestConfiguration::class)
class AccessKeyApiTest(@Autowired private val mvc: MockMvc, @Autowired private val accessKey: AccessKey) {

    @Test
    fun `without a key every call but the version is refused with 401 ACCESS_DENIED`() {
        listOf(mvc.get("/api/v1/channels"), mvc.post("/api/v1/tasks"), mvc.delete("/api/v1/tasks/1?version=1"), mvc.get("/api/v1/unknown"))
            .forEach { call ->
                call.andExpect {
                    status { isUnauthorized() }
                    jsonPath("$.code") { value("ACCESS_DENIED") }
                }
            }
        mvc.get("/api/v1/version").andExpect { status { isOk() } }
    }

    @Test
    fun `a wrong key or another scheme is refused, the right key passes`() {
        val key = ApiTestConfiguration.keyOf(accessKey)
        mvc.get("/api/v1/channels") { header("Authorization", "Bearer x$key") }.andExpect { status { isUnauthorized() } }
        mvc.get("/api/v1/channels") { header("Authorization", "Basic $key") }.andExpect { status { isUnauthorized() } }

        mvc.get("/api/v1/version") { header("Authorization", "Bearer $key") }.andExpect { status { isOk() } }
        mvc.get("/api/v1/channels") { header("Authorization", "Bearer $key") }.andExpect { status { isNotFound() } }
    }
}
