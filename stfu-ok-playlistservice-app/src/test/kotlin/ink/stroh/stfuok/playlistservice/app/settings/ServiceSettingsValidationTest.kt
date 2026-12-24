package ink.stroh.stfuok.playlistservice.app.settings

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS5 test 5 (P4): an invalid value refuses the start with one message naming key and value, never a password. */
class ServiceSettingsValidationTest {
    @TempDir
    lateinit var folder: Path

    private fun refusal(vararg values: Pair<String, String>): String =
        assertFailsWith<ServiceSettingsException> { ServiceSettings.from(mapOf(*values)::get) }.message.orEmpty()

    @Test
    fun `an invalid port refuses the start naming key and value`() {
        listOf("abc", "0", "70000").forEach { port ->
            val message = refusal(ServiceSettings.PORT to port)

            assertTrue(ServiceSettings.PORT in message && "'$port'" in message, message)
        }
    }

    @Test
    fun `an invalid log level refuses the start`() {
        val message = refusal(ServiceSettings.LOG_LEVEL to "loud")

        assertTrue(ServiceSettings.LOG_LEVEL in message && "'loud'" in message, message)
    }

    @Test
    fun `an invalid setup question or reachable value refuses the start`() {
        assertTrue("'maybe'" in refusal(ServiceSettings.SETUP_QUESTION to "maybe"))
        assertTrue("'yes'" in refusal(ServiceSettings.REACHABLE to "yes"))
    }

    @Test
    fun `half a pem pair refuses the start naming the missing key`() {
        val message = refusal(ServiceSettings.TLS_CERTIFICATE to "/etc/cert.pem")

        assertTrue(ServiceSettings.TLS_PRIVATE_KEY in message, message)
    }

    @Test
    fun `a pem pair and a keystore together refuse the start`() {
        val message = refusal(
            ServiceSettings.TLS_CERTIFICATE to "/etc/cert.pem",
            ServiceSettings.TLS_PRIVATE_KEY to "/etc/key.pem",
            ServiceSettings.TLS_KEYSTORE to "/etc/service.p12",
        )

        assertTrue(ServiceSettings.TLS_KEYSTORE in message, message)
    }

    @Test
    fun `pem files and a keystore with its password are read from the keys`() {
        val pem = ServiceSettings.from(mapOf(ServiceSettings.TLS_CERTIFICATE to "/etc/cert.pem", ServiceSettings.TLS_PRIVATE_KEY to "/etc/key.pem")::get).tls
        val password = folder.resolve("password").also { it.writeText("geheim\n") }
        val keystore = ServiceSettings.from(mapOf(ServiceSettings.TLS_KEYSTORE to "/etc/service.p12", ServiceSettings.TLS_KEYSTORE_PASSWORD_FILE to "$password")::get).tls
        val fromEnvironment = ServiceSettings.from(mapOf(ServiceSettings.TLS_KEYSTORE to "/etc/service.p12", ServiceSettings.TLS_KEYSTORE_PASSWORD_VARIABLE to "auch-geheim")::get).tls

        assertEquals(TlsSource.Pem(Path.of("/etc/cert.pem"), Path.of("/etc/key.pem")), pem)
        assertEquals("geheim", assertIs<TlsSource.Keystore>(keystore).password)
        assertEquals("auch-geheim", assertIs<TlsSource.Keystore>(fromEnvironment).password)
        assertFalse("geheim" in keystore.toString())
    }

    @Test
    fun `an unreadable keystore password file refuses the start naming the file, never a password`() {
        val missing = folder.resolve("missing-password")

        val message = refusal(ServiceSettings.TLS_KEYSTORE to "/etc/service.p12", ServiceSettings.TLS_KEYSTORE_PASSWORD_FILE to "$missing")

        assertTrue("$missing" in message, message)
    }

}
