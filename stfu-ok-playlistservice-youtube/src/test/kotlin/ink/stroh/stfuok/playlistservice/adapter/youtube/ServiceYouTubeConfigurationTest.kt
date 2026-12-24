package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.time.Clock
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** PS4 tests 3 and 16 (P9): the YouTube port PS5 imports. */
class ServiceYouTubeConfigurationTest {
    private val runner = ApplicationContextRunner()
        .withUserConfiguration(ServiceYouTubeConfiguration::class.java)
        .withBean(TokenStore::class.java, { InMemoryTokenStore() })
        .withBean(Clock::class.java, { Clock.systemUTC() })
        // Blank values hide client variables the machine running the tests may have set.
        .withPropertyValues("STFU_GOOGLE_CLIENT_ID=", "STFU_GOOGLE_CLIENT_SECRET=")

    @Test
    fun `without a client the start is refused naming the variables and the property`() {
        runner.run { context ->
            val failure = assertNotNull(context.startupFailure)
            val text = generateSequence(failure as Throwable) { it.cause }.joinToString(" | ") { it.message.orEmpty() }

            assertTrue("STFU_GOOGLE_CLIENT_ID" in text && "STFU_GOOGLE_CLIENT_SECRET" in text, text)
            assertTrue("stfu.playlistservice.google.client-file" in text, text)
        }
    }
}
