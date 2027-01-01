package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q314 (c): the service on this computer, read from its instance folder. */
class LocalServiceTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun theServicesDefaultFolderIsUsedUnlessTheSettingsNameAnother() {
        val default = LocalService.folder(null, "Linux", "/home/u", mapOf("XDG_DATA_HOME" to "/data"))
        val chosen = LocalService.folder(folder, "Linux", "/home/u", mapOf("XDG_DATA_HOME" to "/data"))

        assertEquals(Path.of("/data", "stfu-ok-playlistservice"), default)
        assertEquals(folder, chosen)
    }

    @Test
    fun thePortComesFromTheServicesSettingsFileElseItsDefault() {
        val withoutFile = LocalService.port(folder)
        Files.writeString(folder.resolve("playlistservice.properties"), "stfuok.playlistservice.server.port=8443\nstfuok.playlistservice.log-level=debug\n")

        assertEquals(45892 to 8443, withoutFile to LocalService.port(folder))
    }

    private fun setUpService(port: Int? = null): TestCertificates.Pem {
        val certificate = TestCertificates.selfSigned()
        Files.writeString(folder.resolve("access-key"), "the-key\n")
        Files.createDirectories(folder.resolve("tls"))
        Files.writeString(folder.resolve("tls/self-signed-certificate.pem"), certificate.text)
        port?.let { Files.writeString(folder.resolve("playlistservice.properties"), "stfuok.playlistservice.server.port=$it\n") }
        return certificate
    }

    @Test
    fun theConnectionUsesLocalhostTheKeyFileAndTheSelfSignedCertificate() {
        val certificate = setUpService(port = 8443)

        val found = LocalService.read(folder)

        assertEquals(LocalService.Reading.Found(PlaylistServiceConnection("localhost:8443", "the-key", certificate.fingerprint)), found)
    }

    @Test
    fun aGivenCertificateIsUsedInsteadOfTheSelfSignedOneAndARelativePathCountsFromTheFolder() {
        setUpService()
        val given = TestCertificates.selfSigned()
        Files.writeString(folder.resolve("issued.pem"), given.text)
        Files.writeString(folder.resolve("playlistservice.properties"), "stfuok.playlistservice.tls.certificate=issued.pem\n")

        val found = LocalService.read(folder) as LocalService.Reading.Found

        assertEquals(given.fingerprint, found.connection.trustedFingerprint)
    }

    @Test
    fun aKeystoreLeavesTheCertificateToTheSystemsTrust() {
        setUpService()
        Files.writeString(folder.resolve("playlistservice.properties"), "stfuok.playlistservice.tls.keystore=service.p12\n")

        val found = LocalService.read(folder) as LocalService.Reading.Found

        assertEquals(null, found.connection.trustedFingerprint)
    }

    @Test
    fun withoutAnInstanceFolderOrKeyNoServiceIsSetUpHere() {
        val missing = LocalService.read(folder.resolve("none"))
        val empty = LocalService.read(folder)

        assertEquals(listOf(LocalService.Reading.Missing, LocalService.Reading.Missing), listOf(missing, empty))
        assertEquals(
            "Kein Playlistservice auf diesem Computer eingerichtet",
            ControlTexts(java.util.Locale.GERMAN).text("local.missing"),
        )
    }

    @Test
    fun anUnreadableKeyFileIsReportedWithoutCrashing() {
        Files.createDirectories(folder.resolve("access-key"))

        val unreadable = LocalService.read(folder)

        val reason = (unreadable as LocalService.Reading.Unreadable).reason
        assertEquals(true, "access-key" in reason, reason)
        assertEquals(
            "Der Zugangsschlüssel des Playlistservice kann nicht gelesen werden: x",
            ControlTexts(java.util.Locale.GERMAN).text("local.unreadable", "x"),
        )
    }
}
