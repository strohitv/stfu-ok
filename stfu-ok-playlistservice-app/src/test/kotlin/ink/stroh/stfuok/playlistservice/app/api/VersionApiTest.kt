package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

/** PS5 test 19 (P11, DEC Q295): the version, without the access key. */
@WebMvcTest(VersionController::class)
@Import(ApiTestConfiguration::class)
class VersionApiTest(@Autowired private val mvc: MockMvc) {

    @Test
    fun `the version and the api version come without a key`() {
        mvc.get("/api/v1/version").andExpect {
            status { isOk() }
            jsonPath("$.version") { value("9.9.9-test") }
            jsonPath("$.apiVersion") { value(1) }
        }
    }
}
