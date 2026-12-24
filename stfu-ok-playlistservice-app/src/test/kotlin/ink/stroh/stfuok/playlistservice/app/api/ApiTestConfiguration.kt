package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import org.springframework.boot.test.context.TestConfiguration
import java.nio.file.Files
import org.springframework.context.annotation.Bean

/** What the API slices need besides the controllers. */
@TestConfiguration(proxyBeanMethods = false)
class ApiTestConfiguration {
    @Bean
    fun serviceVersion() = ServiceVersion("9.9.9-test")

    /** A key in a fresh folder; tests read it with [keyOf]. */
    @Bean
    fun accessKey(): AccessKey = AccessKey.open(Files.createTempDirectory("ps5-api"))

    companion object {
        /** The key text of [accessKey] (only tests read the file). */
        fun keyOf(accessKey: AccessKey): String = Files.readString(accessKey.file).trim()
    }
}
