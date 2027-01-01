package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Clock
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** PS4 tests 3 and 16 (P9): the YouTube port PS5 imports. */
class ServiceYouTubeConfigurationTest {
    private val runner = ApplicationContextRunner()
        .withUserConfiguration(ServiceYouTubeConfiguration::class.java)
        .withBean(TokenStore::class.java, { InMemoryTokenStore() })
        .withBean(Clock::class.java, { Clock.systemUTC() })
        // Blank values hide client variables the machine running the tests may have set.
        .withPropertyValues("STFUOK_GOOGLE_CLIENT_ID=", "STFUOK_GOOGLE_CLIENT_SECRET=")

    @TempDir
    lateinit var folder: Path

    @Test
    fun `with a client file the context gives a working youtube port`() {
        val file = folder.resolve("client.json")
        file.writeText("""{"installed":{"client_id":"file-id","client_secret":"file-secret"}}""")

        runner.withPropertyValues("stfuok.playlistservice.google.client-file=$file").run { context ->
            val youTube = context.getBean(YouTubePort::class.java)

            // No token stored: answered without any call to Google.
            assertEquals(YouTubeResult.Kind.REVOKED, assertIs<YouTubeResult.Failed>(youTube.video(ChannelId(1), "video000001")).kind)
        }
    }

    @Test
    fun `without a client the start is refused naming the variables and the property`() {
        runner.run { context ->
            val failure = assertNotNull(context.startupFailure)
            val text = generateSequence(failure as Throwable) { it.cause }.joinToString(" | ") { it.message.orEmpty() }

            assertTrue("STFUOK_GOOGLE_CLIENT_ID" in text && "STFUOK_GOOGLE_CLIENT_SECRET" in text, text)
            assertTrue("stfuok.playlistservice.google.client-file" in text, text)
        }
    }
}
