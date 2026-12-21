package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.ossecrets.SecretStoreException
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS3 P11, test 20: the token store PS5 imports, in the instance folder the persistence configuration names. */
class ServiceCredentialsConfigurationTest {

    @TempDir
    lateinit var folder: Path

    @Test
    fun withoutTheOsStoreTheTokensGoToTheTokenFileOfTheInstanceFolder() {
        ApplicationContextRunner()
            .withUserConfiguration(ServiceCredentialsConfiguration::class.java)
            .withBean("playlistServiceFolder", Path::class.java, { folder })
            .withBean(Clock::class.java, { Clock.systemUTC() })
            .withBean("failingOpener", OsTokenStoreOpener::class.java, { OsTokenStoreOpener { throw SecretStoreException("no secure storage in this test") } }, { it.isPrimary = true })
            .run { context ->
                context.getBean(TokenStore::class.java).save(ChannelId(1), "token")

                assertTrue(Files.isRegularFile(folder.resolve("tokens.properties")))
                assertEquals("token", TokenFileStore(folder.resolve("tokens.properties"), Clock.systemUTC(), RecordingLogger()).load(ChannelId(1)))
            }
    }
}
