package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.ossecrets.SecretStoreException
import ink.stroh.stfuok.playlistservice.adapter.credentials.OsTokenStoreOpener
import ink.stroh.stfuok.playlistservice.app.PlaylistService
import ink.stroh.stfuok.playlistservice.app.start.ServiceLauncher
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import org.springframework.boot.SpringApplication
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationListener
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import kotlin.system.exitProcess

/**
 * CS7a3 P1 (DEC Q392 a): STFU-OK Playlistservice with a fake YouTube, for checks by hand without a Google sign-in;
 * built as the full-app ITs build the service. Never part of a release.
 */
object PlaylistServiceMock {
    fun application(): SpringApplication = PlaylistService.application(MockServiceConfiguration::class.java)
}

/** P2, P3, P5: the fakes in place of Google and of the OS secure storage, and the test channel from the start. */
@Configuration(proxyBeanMethods = false)
class MockServiceConfiguration {
    @Bean
    @Primary
    fun mockYouTube(): MockYouTube = MockYouTube()

    /** P5: never the OS secure storage; the tokens go to the token file in the mock's folder. */
    @Bean
    @Primary
    fun noSecureStorage() = OsTokenStoreOpener { throw SecretStoreException("stfu-ok-playlistservice-mock: no secure storage") }

    @Bean
    fun mockServiceStart(channels: ChannelPort): ApplicationListener<ApplicationReadyEvent> =
        ApplicationListener { MockServiceStart(channels).linkTestChannel() }
}

/** P4-P6: its own folder, made-up client data, and no setup question (the real start asks first, PS9). */
fun main(args: Array<String>) {
    MockServiceData.prepare(args, System.getProperties(), System.getenv(), System.getProperty("os.name"), System.getProperty("user.home"))
    val code = ServiceLauncher.launch(System.err) { PlaylistServiceMock.application().run(*args) }
    if (code != 0) exitProcess(code)
}
