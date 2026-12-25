package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals

/** PS7c item 18 (DEC Q315 a): the control program stops the service on this computer through the API, with the key. */
@WebMvcTest(StopController::class)
@Import(ApiTestConfiguration::class)
class StopApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val accessKey: AccessKey,
    @Autowired private val stops: ApiTestConfiguration.RecordedStops,
) {
    @Test
    fun `a stop with the key is accepted and ends the service, without the key it is refused`() {
        mvc.post("/api/v1/stop").andExpect { status { isUnauthorized() } }
        val refused = stops.count

        mvc.post("/api/v1/stop") { header("Authorization", "Bearer ${ApiTestConfiguration.keyOf(accessKey)}") }.andExpect {
            status { isAccepted() }
        }

        assertEquals(0 to 1, refused to stops.count)
    }
}
