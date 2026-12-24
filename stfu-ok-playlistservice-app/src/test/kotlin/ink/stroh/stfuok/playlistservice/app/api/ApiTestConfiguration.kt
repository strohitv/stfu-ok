package ink.stroh.stfuok.playlistservice.app.api

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean

/** What the API slices need besides the controllers. */
@TestConfiguration(proxyBeanMethods = false)
class ApiTestConfiguration {
    @Bean
    fun serviceVersion() = ServiceVersion("9.9.9-test")
}
