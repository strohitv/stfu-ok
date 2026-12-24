package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import ink.stroh.stfuok.playlistservice.app.settings.LogLevel
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.put
import kotlin.test.assertEquals

/** PS5 test 25 (P5, DEC Q309): log level and setup question through the API. */
@WebMvcTest(SettingsController::class)
// Each test starts with the default settings.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Import(ApiTestConfiguration::class)
class SettingsApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val applied: ApiTestConfiguration.AppliedLogLevels,
    @Autowired accessKey: AccessKey,
) {
    private val bearer = "Bearer ${ApiTestConfiguration.keyOf(accessKey)}"

    @Test
    fun `get gives the log level and the setup question with whether they are overridden`() {
        mvc.get("/api/v1/settings") { header("Authorization", bearer) }.andExpect {
            status { isOk() }
            jsonPath("$.logLevel") { value("INFO") }
            jsonPath("$.logLevelOverridden") { value(false) }
            jsonPath("$.setupQuestion") { value("ASK") }
            jsonPath("$.setupQuestionOverridden") { value(false) }
        }
    }

    @Test
    fun `put changes the log level at once`() {
        mvc.put("/api/v1/settings") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"logLevel":"DEBUG"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.logLevel") { value("DEBUG") }
            jsonPath("$.setupQuestion") { value("ASK") }
        }

        assertEquals(listOf(LogLevel.DEBUG), applied.levels)
    }

    @Test
    fun `an invalid value is 400 and changes nothing`() {
        mvc.put("/api/v1/settings") {
            header("Authorization", bearer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"logLevel":"DEBUG","setupQuestion":"vielleicht"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_REQUEST") }
        }

        mvc.get("/api/v1/settings") { header("Authorization", bearer) }.andExpect { jsonPath("$.logLevel") { value("INFO") } }
        assertEquals(emptyList(), applied.levels)
    }
}
