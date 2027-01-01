package ink.stroh.stfuok.playlistservice.app.start

import org.junit.jupiter.api.io.TempDir
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** PS5 tests 7 and 5 (P8, P4): the environment is prepared before anything else runs. */
class ServiceEnvironmentPreparationTest {
    @TempDir
    lateinit var folder: Path

    private val preparations = mutableListOf<ServiceEnvironmentPreparation>()

    @AfterTest
    fun release() = preparations.forEach(ServiceEnvironmentPreparation::release)

    private fun environment(vararg values: Pair<String, Any>) = StandardEnvironment().apply {
        propertySources.addFirst(MapPropertySource("commandLineArgs", mapOf("stfuok.playlistservice.folder" to "$folder", *values)))
    }

    private fun prepare(environment: StandardEnvironment) =
        ServiceEnvironmentPreparation("Linux", "/home/test", emptyMap()).also { preparations += it }.prepare(environment)

    @Test
    fun `a second service on the same instance folder is refused naming the folder`() {
        prepare(environment())

        val failure = assertFailsWith<ServiceStartException> { prepare(environment()) }

        assertTrue("$folder" in failure.message.orEmpty(), failure.message)
    }

    @Test
    fun `the settings file is read and an invalid setting refuses the start and frees the folder`() {
        folder.resolve("playlistservice.properties").writeText("stfuok.playlistservice.server.port=abc\n")

        val failure = assertFailsWith<ServiceStartException> { prepare(environment()) }

        assertTrue("stfuok.playlistservice.server.port" in failure.message.orEmpty(), failure.message)
        prepare(environment(ServiceSettings.PORT to "4000"))
    }

    @Test
    fun `the log goes to logs in the instance folder at the chosen level, ten files of 10 MB`() {
        val environment = environment(ServiceSettings.LOG_LEVEL to "debug")

        prepare(environment)

        assertEquals("${folder.resolve("logs").resolve("playlistservice.log")}", environment.getProperty("logging.file.name"))
        assertEquals("DEBUG", environment.getProperty("logging.level.root"))
        assertEquals("10MB", environment.getProperty("logging.logback.rollingpolicy.max-file-size"))
        assertEquals("100MB", environment.getProperty("logging.logback.rollingpolicy.total-size-cap"))
    }

    /** PS5 tests 11, 12 and 24 (P1, P10, P11): Spring Boot's own keys for the service. */
    @Test
    fun `flyway auto-configuration is off, the stop is graceful and errors carry no stack trace`() {
        val environment = environment()

        prepare(environment)

        assertEquals("false", environment.getProperty("spring.flyway.enabled"))
        assertEquals("graceful", environment.getProperty("server.shutdown"))
        assertEquals("30s", environment.getProperty("spring.lifecycle.timeout-per-shutdown-phase"))
        assertEquals("never", environment.getProperty("server.error.include-stacktrace"))
    }
}
