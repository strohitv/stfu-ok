package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS7a items 8-10, P5: the status line. */
class ConnectionModelTest {
    private val fake = FakePlaylistServiceClient(version = "1.2.3")
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val model = ConnectionModel(fake, "pi.local", WindowTexts(Locale.GERMAN), worker, fx)

    @Test
    fun openingConnectsAndShowsAddressVersionAndState() {
        model.connect()

        assertEquals("Verbinde ...", model.state.get())
        assertFalse(model.connected.get())
        settle(worker, fx)
        assertEquals("pi.local", model.address)
        assertEquals("Version 1.2.3", model.version.get())
        assertEquals("Verbunden", model.state.get())
        assertTrue(model.connected.get())
    }

    @Test
    fun eachConnectionErrorHasItsStateAndAServiceErrorDuringWorkChangesNothing() {
        val expected = mapOf(
            ClientError.Unreachable("java.net.ConnectException: refused") to "Nicht erreichbar (java.net.ConnectException: refused)",
            ClientError.UnknownCertificate("AB:CD", "CN=x") to "Zertifikat unbekannt (Fingerabdruck AB:CD)",
            ClientError.CertificateChanged("AB:CD", "EF:01") to "Zertifikat geändert (gemerkt AB:CD, jetzt EF:01)",
            ClientError.AccessDenied to "Zugangsschlüssel falsch",
            ClientError.IncompatibleVersion("9.0.0", 2, 1) to "Version des Playlistservice passt nicht (Dienst 9.0.0 mit API 2, hier API 1)",
            ClientError.InvalidAddress("http://pi") to "Adresse ungültig (http://pi)",
            ClientError.UnexpectedAnswer(502, "Status 502") to "Unerwartete Antwort (Status 502)",
        )
        for ((error, text) in expected) {
            fake.failNext(error)
            model.connect()
            settle(worker, fx)
            assertEquals(text, model.state.get(), "$error")
            assertFalse(model.connected.get())
        }

        model.connect()
        settle(worker, fx)
        model.report(ClientError.ServiceError(409, "VERSION_CONFLICT", "CONFLICT", "changed"))
        assertEquals("Verbunden", model.state.get())
        model.report(ClientError.AccessDenied)
        assertEquals("Zugangsschlüssel falsch", model.state.get())
        assertFalse(model.connected.get())
    }

    @Test
    fun reconnectingWorksAgainAndTheSettingsCallbackIsOfferedOnlyWhenTheHostGivesOne() {
        fake.failNext(ClientError.AccessDenied)
        model.connect()
        settle(worker, fx)
        model.connect()
        settle(worker, fx)
        assertTrue(model.connected.get())

        assertFalse(model.canOpenSettings)
        var opened = 0
        val hosted = ConnectionModel(fake, "pi.local", WindowTexts(Locale.GERMAN), worker, fx, openSettings = { opened++ })
        assertTrue(hosted.canOpenSettings)
        hosted.openSettings()
        assertEquals(1, opened)
    }
}
