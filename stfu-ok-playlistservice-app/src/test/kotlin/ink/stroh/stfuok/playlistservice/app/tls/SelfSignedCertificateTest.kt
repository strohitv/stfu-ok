package ink.stroh.stfuok.playlistservice.app.tls

import ink.stroh.stfuok.playlistservice.adapter.credentials.OwnerOnlyFiles
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.security.interfaces.ECPublicKey
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS5 test 13 (P6, DEC Q277): the self-signed certificate of the first start. */
class SelfSignedCertificateTest {
    @TempDir
    lateinit var folder: Path

    private val clock = MutableClock(Instant.parse("2026-12-24T10:00:00Z"))

    @Test
    fun `the first start creates an EC P-256 certificate for ten years with the service's names`() {
        val material = SelfSignedCertificate.ensure(folder, clock, "server-1")

        val certificate = material.certificate
        assertEquals(256, (certificate.publicKey as ECPublicKey).params.order.bitLength())
        assertEquals("CN=STFU-OK Playlistservice", certificate.subjectX500Principal.name)
        assertEquals(clock.instant(), certificate.notBefore.toInstant())
        assertEquals(clock.instant().plus(Duration.ofDays(3652)), certificate.notAfter.toInstant())
        val names = certificate.subjectAlternativeNames.map { it[1].toString() }.toSet()
        assertEquals(setOf("localhost", "server-1", "127.0.0.1", "0:0:0:0:0:0:0:1"), names)
    }

    @Test
    fun `the pair is stored in tls of the instance folder, the key owner-only, and reused at the next start`() {
        val first = SelfSignedCertificate.ensure(folder, clock, "server-1")
        val key = folder.resolve("tls").resolve("self-signed-key.pem")
        val certificate = folder.resolve("tls").resolve("self-signed-certificate.pem")

        val second = SelfSignedCertificate.ensure(folder, clock, "server-1")

        assertTrue(Files.isRegularFile(certificate) && Files.isRegularFile(key))
        assertFalse(OwnerOnlyFiles.restrict(key), "the key was not owner-only")
        assertEquals(first.certificate, second.certificate)
        assertEquals(first.privateKey, second.privateKey)
    }

    @Test
    fun `the fingerprint is the SHA-256 of the certificate in hex pairs`() {
        val material = SelfSignedCertificate.ensure(folder, clock, "server-1")
        val expected = MessageDigest.getInstance("SHA-256").digest(material.certificate.encoded).joinToString(":") { "%02X".format(it) }

        assertEquals(expected, material.fingerprint)
        assertEquals(32, material.fingerprint.split(':').size)
    }
}
