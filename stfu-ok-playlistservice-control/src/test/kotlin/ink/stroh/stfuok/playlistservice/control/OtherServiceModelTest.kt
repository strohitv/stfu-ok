package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.WindowTexts
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q314 (c): "anderer Dienst" with address, key and remembered certificate, tested like in stfu-ok (PS7b P5). */
class OtherServiceModelTest {
    private val direct = Executor { it.run() }
    private val service = FakePlaylistServiceClient(version = "1.2.3")
    private val built = mutableListOf<PlaylistServiceConnection>()
    private val asked = mutableListOf<String>()
    private val warned = mutableListOf<String>()
    private val model = OtherServiceModel(ControlTexts(Locale.GERMAN), ErrorTexts(WindowTexts(Locale.GERMAN)), direct, direct) { connection ->
        built += connection
        service.withKey(connection.accessKey)
    }.apply {
        address.set("playlists.example.org")
        accessKey.set(service.accessKey)
        warn = { warned += it }
    }

    @Test
    fun aTestWithTheEnteredValuesShowsTheVersion() {
        model.testConnection()

        assertEquals("Verbunden, Version 1.2.3", model.testResult.get())
        assertEquals(listOf(PlaylistServiceConnection("playlists.example.org", service.accessKey, null)), built)
    }

    @Test
    fun anUnknownCertificateIsTrustedOnlyOnYesAndTestedAgain() {
        model.askTrust = { asked += it; false }
        service.failNext(ClientError.UnknownCertificate("AB:CD", "CN=playlists"))
        model.testConnection()
        val refused = model.testResult.get() to model.fingerprint.get()
        model.askTrust = { asked += it; true }
        service.failNext(ClientError.UnknownCertificate("AB:CD", "CN=playlists"))

        model.testConnection()

        assertEquals("Zertifikat nicht vertraut" to null, refused)
        assertEquals("Verbunden, Version 1.2.3" to "AB:CD", model.testResult.get() to model.fingerprint.get())
        assertEquals("Zertifikat: AB:CD", model.certificate.get())
        assertEquals(2, asked.size)
        assertEquals("AB:CD", built.last().trustedFingerprint)
    }

    @Test
    fun aChangedCertificateWarnsAndForgettingOrAnotherAddressClearsTheRememberedOne() {
        model.fingerprint.set("AB:CD")
        service.failNext(ClientError.CertificateChanged("AB:CD", "EF:01"))
        model.testConnection()
        val changed = model.testResult.get()
        model.forget()
        val forgotten = model.certificate.get()
        model.fingerprint.set("AB:CD")
        model.address.set("other.example.org")

        assertEquals("Zertifikat geändert", changed)
        assertEquals(1, warned.size)
        assertEquals("Zertifikat: keines", forgotten)
        assertEquals(null, model.fingerprint.get())
    }

    @Test
    fun otherFailuresShowTheWindowsTexts() {
        service.failNext(ClientError.AccessDenied)

        model.testConnection()

        assertEquals("Zugangsschlüssel falsch", model.testResult.get())
    }
}
