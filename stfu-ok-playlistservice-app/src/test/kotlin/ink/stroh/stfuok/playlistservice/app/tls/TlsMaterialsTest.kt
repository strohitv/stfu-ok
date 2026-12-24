package ink.stroh.stfuok.playlistservice.app.tls

import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import ink.stroh.stfuok.playlistservice.app.settings.TlsSource
import ink.stroh.stfuok.playlistservice.app.start.ServiceStartException
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS5 tests 14 and 5 (P4, P6, DEC Q307): a given certificate is used as it is; broken ones refuse the start. */
class TlsMaterialsTest {
    @TempDir
    lateinit var folder: Path

    @TempDir
    lateinit var other: Path

    private val clock = MutableClock()

    /** A certificate made elsewhere, as an operator would give it. */
    private val given by lazy { SelfSignedCertificate.ensure(other.resolve("source"), clock, "given-host") }

    private fun pemFiles(): Pair<Path, Path> {
        val certificate = other.resolve("cert.pem").also { Files.writeString(it, Pem.text(given.certificate)) }
        val key = other.resolve("key.pem").also { Files.writeString(it, Pem.text(given.privateKey)) }
        return certificate to key
    }

    private fun keystoreFile(password: String): Path {
        val store = KeyStore.getInstance("PKCS12").apply {
            load(null, null)
            setKeyEntry("service", given.privateKey, password.toCharArray(), arrayOf(given.certificate))
        }
        return other.resolve("service.p12").also { file -> Files.newOutputStream(file).use { store.store(it, password.toCharArray()) } }
    }

    @Test
    fun `a given pem pair is used and no self-signed certificate is created`() {
        val (certificate, key) = pemFiles()

        val loaded = TlsMaterials.load(TlsSource.Pem(certificate, key), folder, clock, "server-1")

        assertEquals(given.certificate, loaded.certificate)
        assertFalse(Files.exists(folder.resolve("tls")))
    }

    @Test
    fun `a given pkcs12 keystore with its password is used`() {
        val keystore = keystoreFile("passwort")

        val loaded = TlsMaterials.load(TlsSource.Keystore(keystore, "passwort"), folder, clock, "server-1")

        assertEquals(given.certificate, loaded.certificate)
        assertEquals(given.privateKey, loaded.privateKey)
    }

    @Test
    fun `an unreadable certificate refuses the start naming the key and the file`() {
        val (_, key) = pemFiles()
        val missing = other.resolve("missing.pem")

        val message = assertFailsWith<ServiceStartException> { TlsMaterials.load(TlsSource.Pem(missing, key), folder, clock, "server-1") }.message.orEmpty()

        assertTrue(ServiceSettings.TLS_CERTIFICATE in message && "$missing" in message, message)
    }

    @Test
    fun `a wrong keystore password refuses the start naming the keystore, never a password`() {
        val keystore = keystoreFile("passwort")

        val message = assertFailsWith<ServiceStartException> { TlsMaterials.load(TlsSource.Keystore(keystore, "falsch"), folder, clock, "server-1") }.message.orEmpty()

        assertTrue(ServiceSettings.TLS_KEYSTORE in message && "$keystore" in message, message)
        assertFalse("falsch" in message || "passwort" in message, message)
    }

}
