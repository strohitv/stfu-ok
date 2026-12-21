package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import java.nio.file.Path
import java.time.Clock

/** Opens the OS store of the running account; throws SecretStoreException with the reason when it cannot. */
fun interface OsTokenStoreOpener {
    fun open(): TokenStore
}

/**
 * PS3 P11: the service's token store for PS5 to import (no auto-configuration): the OS store when it opens at
 * start, else the owner-only tokens.properties in the instance folder (bean "playlistServiceFolder").
 *
 * Deliberately no @Configuration: stfu-ok scans ink.stroh.stfuok and must never pick it up; PS5 brings it in with
 * @Import, which still runs its @Bean methods.
 */
class ServiceCredentialsConfiguration {

    @Bean
    fun osTokenStoreOpener(): OsTokenStoreOpener = OsTokenStoreOpener { OsTokenStore.open(System.getProperty("os.name")) }

    @Bean
    fun tokenStore(opener: OsTokenStoreOpener, @Qualifier("playlistServiceFolder") folder: Path, clock: Clock): ChoosingTokenStore {
        val log = System.getLogger(ChoosingTokenStore::class.java.name)
        val file = folder.resolve(TokenFileStore.FILE_NAME)
        return ChoosingTokenStore(opener::open, TokenFileStore(file, clock, log), file, log)
    }
}
