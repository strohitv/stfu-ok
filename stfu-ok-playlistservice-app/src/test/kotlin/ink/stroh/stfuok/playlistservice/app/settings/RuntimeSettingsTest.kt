package ink.stroh.stfuok.playlistservice.app.settings

import org.junit.jupiter.api.io.TempDir
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import org.springframework.core.env.SystemEnvironmentPropertySource
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS5 test 25 (P5, DEC Q309): log level and setup question change while the service runs. */
class RuntimeSettingsTest {
    @TempDir
    lateinit var folder: Path

    private val applied = mutableListOf<LogLevel>()

    /** An environment as Spring Boot builds it: no system environment of the machine running the tests. */
    private fun environment() = StandardEnvironment().apply {
        propertySources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)
        propertySources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME)
        ServiceSettingsFile.addTo(this, folder)
    }

    private fun runtime(environment: StandardEnvironment) = RuntimeSettings(environment, SettingsFileWriter(folder)) { applied += it }

    @Test
    fun `the current values come from the settings and are not overridden by default`() {
        val settings = runtime(environment())

        assertEquals(RuntimeSettings.Values(LogLevel.INFO, false, SetupQuestion.ASK, false), settings.current())
    }

    @Test
    fun `a value given as start argument or environment variable is overridden`() {
        val environment = environment().apply {
            propertySources.addFirst(MapPropertySource("commandLineArgs", mapOf(ServiceSettings.LOG_LEVEL to "warn")))
            propertySources.addAfter("commandLineArgs", SystemEnvironmentPropertySource("systemEnvironment", mapOf("STFUOK_PLAYLISTSERVICE_SETUP_QUESTION" to "never")))
        }

        assertEquals(RuntimeSettings.Values(LogLevel.WARN, true, SetupQuestion.NEVER, true), runtime(environment).current())
    }

    @Test
    fun `a change applies the log level at once and writes the file`() {
        val settings = runtime(environment())

        settings.change(logLevel = "debug", setupQuestion = "never")

        assertEquals(listOf(LogLevel.DEBUG), applied)
        assertEquals(RuntimeSettings.Values(LogLevel.DEBUG, false, SetupQuestion.NEVER, false), settings.current())
        val file = Files.readString(folder.resolve("playlistservice.properties"))
        assertTrue("stfuok.playlistservice.log-level=debug" in file && "stfuok.playlistservice.setup-question=never" in file, file)
    }

    @Test
    fun `an invalid value changes nothing`() {
        val settings = runtime(environment())

        assertFailsWith<ServiceSettingsException> { settings.change(logLevel = "debug", setupQuestion = "vielleicht") }

        assertEquals(emptyList(), applied)
        assertEquals(LogLevel.INFO, settings.current().logLevel)
        assertFalse(Files.exists(folder.resolve("playlistservice.properties")))
    }

}
