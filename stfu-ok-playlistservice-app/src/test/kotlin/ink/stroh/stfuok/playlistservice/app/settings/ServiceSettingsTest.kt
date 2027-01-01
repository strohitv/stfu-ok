package ink.stroh.stfuok.playlistservice.app.settings

import org.junit.jupiter.api.io.TempDir
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import org.springframework.core.env.SystemEnvironmentPropertySource
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS5 test 3 (P3, P4): defaults, the settings file, and start arguments and environment variables over it. */
class ServiceSettingsTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `without any value the defaults apply`() {
        val settings = ServiceSettings.from { null }

        assertEquals(45892, settings.port)
        assertEquals(false, settings.reachableFromOtherComputers)
        assertEquals(TlsSource.SelfSigned, settings.tls)
        assertEquals(LogLevel.INFO, settings.logLevel)
        assertEquals(SetupQuestion.ASK, settings.setupQuestion)
    }

    @Test
    fun `the settings file gives values and start arguments and environment variables win over it`() {
        folder.resolve("playlistservice.properties").writeText(
            "# comment\nstfuok.playlistservice.server.port=4000\nstfuok.playlistservice.log-level=debug\nstfuok.playlistservice.setup-question=never\n",
        )
        val environment = StandardEnvironment().apply {
            propertySources.replace(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                SystemEnvironmentPropertySource(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, mapOf("STFUOK_PLAYLISTSERVICE_SERVER_PORT" to "5000")),
            )
            propertySources.addFirst(MapPropertySource("commandLineArgs", mapOf("stfuok.playlistservice.log-level" to "warn")))
        }

        ServiceSettingsFile.addTo(environment, folder)
        val settings = ServiceSettings.from(environment::getProperty)

        assertEquals(5000, settings.port)
        assertEquals(LogLevel.WARN, settings.logLevel)
        assertEquals(SetupQuestion.NEVER, settings.setupQuestion)
    }

    @Test
    fun `a missing settings file is no error and is not created`() {
        val environment = StandardEnvironment()

        ServiceSettingsFile.addTo(environment, folder)

        assertEquals(45892, ServiceSettings.from(environment::getProperty).port)
        assertEquals(false, folder.resolve("playlistservice.properties").toFile().exists())
    }
}
