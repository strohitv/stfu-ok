package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals

/** PS5 test 18 (P7): a new key is answered once and written; the old one stops working at once. */
@WebMvcTest(AccessKeyController::class)
// Each test starts with empty fakes and a new key.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Import(ApiTestConfiguration::class)
class AccessKeyRenewalApiTest(@Autowired private val mvc: MockMvc, @Autowired private val accessKey: AccessKey) {

    @Test
    fun `post access-key answers a new key and the old one gets 401`() {
        val old = ApiTestConfiguration.keyOf(accessKey)

        val answer = mvc.post("/api/v1/access-key") { header("Authorization", "Bearer $old") }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsString
        val renewed = Regex("\"accessKey\"\\s*:\\s*\"([^\"]+)\"").find(answer)!!.groupValues[1]

        assertEquals(renewed, ApiTestConfiguration.keyOf(accessKey))
        mvc.post("/api/v1/access-key") { header("Authorization", "Bearer $old") }.andExpect { status { isUnauthorized() } }
    }
}
