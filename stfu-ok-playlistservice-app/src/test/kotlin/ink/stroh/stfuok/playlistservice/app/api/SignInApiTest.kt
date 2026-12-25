package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.testapp.ApiTestConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

/** PS7a item 4, P3 (DEC Q279): the window signs in with the client the service redeems codes with. */
@WebMvcTest(SignInController::class)
@Import(ApiTestConfiguration::class)
class SignInApiTest(@Autowired private val mvc: MockMvc, @Autowired private val accessKey: AccessKey) {

    @Test
    fun `the sign-in data name the service's client id and the youtube scope, with the key only`() {
        mvc.get("/api/v1/sign-in") { header("Authorization", "Bearer ${ApiTestConfiguration.keyOf(accessKey)}") }.andExpect {
            status { isOk() }
            jsonPath("$.clientId") { value("client-id-test.apps.googleusercontent.com") }
            jsonPath("$.scope") { value("https://www.googleapis.com/auth/youtube") }
        }
        mvc.get("/api/v1/sign-in").andExpect { status { isUnauthorized() } }
    }
}
