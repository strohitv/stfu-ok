package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.credentials.ChoosingCredentialStore
import ink.stroh.stfuok.adapter.credentials.EncryptedFileCredentialStore
import ink.stroh.stfuok.adapter.credentials.MachineIdentity
import ink.stroh.stfuok.adapter.credentials.OsCredentialStores
import ink.stroh.stfuok.adapter.persistence.DatabaseSettings
import ink.stroh.stfuok.core.application.CredentialStoreService
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.port.inbound.CredentialStorePort
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

/**
 * The credential store (spec/06 rule 4, DEC Q88-Q92): the OS secure storage under the service "stfu-ok", chosen at
 * startup, else the encrypted file "credentials.enc" in the app data folder, beside stfu-ok.db.
 */
@Configuration(proxyBeanMethods = false)
class CredentialConfiguration {

    @Bean
    fun credentialStore(database: DatabaseSettings, clock: Clock): ChoosingCredentialStore = ChoosingCredentialStore(
        { OsCredentialStores.open(System.getProperty("os.name"), SERVICE) },
        EncryptedFileCredentialStore(
            database.sqliteFile.toAbsolutePath().resolveSibling("credentials.enc"),
            MachineIdentity::ofThisMachine,
            clock,
            System.getLogger(EncryptedFileCredentialStore::class.java.name),
        ),
        System.getLogger(ChoosingCredentialStore::class.java.name),
    )

    @Bean
    fun credentialStorePort(store: ChoosingCredentialStore): CredentialStorePort =
        PermissionEnforcement.protect(CredentialStorePort::class.java, CredentialStoreService(store))

    private companion object {
        const val SERVICE = "stfu-ok"
    }
}
