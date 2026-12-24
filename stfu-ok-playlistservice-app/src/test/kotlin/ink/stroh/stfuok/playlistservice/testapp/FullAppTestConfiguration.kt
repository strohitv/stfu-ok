package ink.stroh.stfuok.playlistservice.testapp

import ink.stroh.stfuok.ossecrets.SecretStoreException
import ink.stroh.stfuok.playlistservice.adapter.credentials.OsTokenStoreOpener
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary

/** For the full-app ITs: FakeYouTube instead of Google, and the token file instead of the machine's keyring. */
@Configuration(proxyBeanMethods = false)
class FullAppTestConfiguration {
    @Bean
    @Primary
    fun fakeYouTube(): FakeYouTube = FakeYouTube()

    @Bean
    @Primary
    fun failingOpener() = OsTokenStoreOpener { throw SecretStoreException("no secure storage in this test") }
}
