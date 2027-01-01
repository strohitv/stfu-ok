package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.adapter.credentials.OsCredentialStores
import ink.stroh.stfuok.core.domain.CredentialStoreKind
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CredentialStoreInfo
import ink.stroh.stfuok.core.port.inbound.CredentialStorePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

/** spec/06 rule 4, DEC Q91: the app chooses the credential store at startup and tells which one it uses. */
class CredentialStoreIT {

    @TempDir
    lateinit var directory: Path

    @Test
    fun theAppUsesTheOsStoreWhenItOpensElseTheFileAndSaysSoWithoutWritingAnything() {
        val osStoreOpens = try {
            (OsCredentialStores.open(System.getProperty("os.name"), "stfu-ok-test") as? AutoCloseable)?.close()
            true
        } catch (_: CredentialStoreException) {
            false
        }

        SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}")
            .use { context ->
                val result = context.getBean(CredentialStorePort::class.java).credentialStore(CallerContext.LOCAL_DESKTOP)

                val info = assertIs<UseCaseResult.Success<*>>(result).value as CredentialStoreInfo
                assertEquals(if (osStoreOpens) CredentialStoreKind.OS_STORE else CredentialStoreKind.FILE_FALLBACK, info.status.kind)
            }
        assertFalse(Files.exists(directory.resolve("credentials.enc")))
    }
}
