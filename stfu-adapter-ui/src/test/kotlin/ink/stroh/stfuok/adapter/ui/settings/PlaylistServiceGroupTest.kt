package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.update.FakeUpdatePort
import ink.stroh.stfuok.core.application.PlaylistServiceConnectionService
import ink.stroh.stfuok.core.domain.ConnectionFailure
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.domain.ServiceTrust
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.testkit.FakePlaylistServiceConnector
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The group "Playlistservice" of the settings dialog (DEC Q289, PS7b P5, P6). */
class PlaylistServiceGroupTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val connection = FakePlaylistServiceConnectionPort { where == "core" }
    private val reported = mutableListOf<String>()

    private val queued = ArrayDeque<Runnable>()
    private val coreQueue = Executor { task -> queued += Runnable { val before = where; where = "core"; task.run(); where = before } }
    private fun runCore() { while (queued.isNotEmpty()) queued.removeFirst().run() }

    private val settingsPort = FakeSettingsPort { where == "core" }

    private fun model(core: Executor = marking("core")) = SettingsModel(settingsPort, FakeUpdatePort(), connection, messages, core, marking("fx")).apply {
        onError = { reported += "$where $it" }
        onClose = { reported += "$where close" }
    }

    private fun opened() = model().apply { open() }.playlistService

    @Test
    fun openingFillsTheGroupWithAnEmptyKeyField() {
        val fresh = opened()
        connection.settings.save(PlaylistServiceSettings(true, "playlists.example.org", "AB:CD"))
        connection.credentials.save(PlaylistServiceConnectionService.ACCESS_KEY, "key-1")
        val stored = opened()

        assertEquals(
            listOf<Any?>(false, "localhost", "", "nicht gespeichert", "Zertifikat: keines"),
            listOf(fresh.enabled.get(), fresh.address.get(), fresh.accessKey.get(), fresh.accessKeyPrompt.get(), fresh.certificate.get()),
        )
        assertEquals(
            listOf<Any?>(true, "playlists.example.org", "", "gespeichert", "Zertifikat: AB:CD"),
            listOf(stored.enabled.get(), stored.address.get(), stored.accessKey.get(), stored.accessKeyPrompt.get(), stored.certificate.get()),
        )
        assertEquals(listOf("connection", "connection"), connection.calls)
    }

    private fun storeConnection(fingerprint: String? = "AB:CD") {
        connection.settings.save(PlaylistServiceSettings(true, "playlists.example.org", fingerprint))
        connection.credentials.save(PlaylistServiceConnectionService.ACCESS_KEY, "key-1")
    }

    @Test
    fun forgettingClearsTheCertificateOnlyInTheDialog() {
        storeConnection()
        val group = opened()

        group.forget()

        assertEquals(null to "Zertifikat: keines", group.fingerprint.get() to group.certificate.get())
        assertEquals("AB:CD", connection.settings.load().trustedFingerprint)
        assertEquals(listOf("connection"), connection.calls)
    }

    @Test
    fun anotherAddressForgetsTheCertificateOfTheOldOne() {
        storeConnection()
        val group = opened()
        val kept = group.fingerprint.get()

        group.address.set("other.example.org")

        assertEquals("AB:CD" to null, kept to group.fingerprint.get())
    }

    @Test
    fun aTestShowsThatItRunsAndThenTheVersionAndWhyTheServiceIsTrusted() {
        storeConnection(fingerprint = null)
        val group = model(coreQueue).apply { open() }.playlistService
        runCore()
        val shown = mutableListOf<String>()

        for (trust in ServiceTrust.entries) {
            connection.connector.next = ConnectionTestResult.Connected("1.2.3", trust)
            group.testConnection()
            shown += group.testResult.get()
            runCore()
            shown += group.testResult.get()
        }

        assertEquals(
            listOf("Teste ...", "Verbunden, Version 1.2.3, vom System vertraut", "Teste ...", "Verbunden, Version 1.2.3, gemerktes Zertifikat"),
            shown,
        )
        assertEquals(listOf("playlists.example.org", "key-1", null), connection.connector.lastTest)
        assertEquals(listOf("connection", "testConnection", "testConnection"), connection.calls)
    }

    @Test
    fun anUnknownCertificateIsTrustedOnlyWhenTheUserSaysYesAndThenTestedAgain() {
        storeConnection(fingerprint = null)
        connection.credentials.save(PlaylistServiceConnectionService.ACCESS_KEY, FakePlaylistServiceConnector.ACCESS_KEY)
        val group = opened()
        val asked = mutableListOf<String>()
        fun answerWith(yes: Boolean): String {
            group.askTrust = { question -> asked += question; yes }
            connection.connector.next = ConnectionTestResult.UnknownCertificate("AB:CD", "CN=playlists")
            group.testConnection()
            return group.testResult.get()
        }

        val refused = answerWith(false)
        val refusedFingerprint = group.fingerprint.get()
        val trusted = answerWith(true)

        assertEquals("Zertifikat nicht vertraut" to null, refused to refusedFingerprint)
        assertEquals("Verbunden, Version 1.0.0-fake, gemerktes Zertifikat" to "AB:CD", trusted to group.fingerprint.get())
        assertEquals(2, asked.size)
        assertEquals(
            "Der Playlistservice zeigt ein unbekanntes Zertifikat.\nFingerabdruck: AB:CD\nInhaber: CN=playlists\n\nDiesem Zertifikat vertrauen?",
            asked.first(),
        )
        assertEquals(listOf("playlists.example.org", FakePlaylistServiceConnector.ACCESS_KEY, "AB:CD"), connection.connector.lastTest)
    }

    @Test
    fun aChangedCertificateIsRefusedWithAWarningAndTheRememberedOneStays() {
        storeConnection(fingerprint = "AB:CD")
        val group = opened()
        connection.connector.next = ConnectionTestResult.CertificateChanged("AB:CD", "EF:01")

        group.testConnection()

        assertEquals("Zertifikat geändert" to "AB:CD", group.testResult.get() to group.fingerprint.get())
        assertEquals(
            listOf(
                "fx Der Playlistservice zeigt ein anderes Zertifikat als das gemerkte.\nGemerkt: AB:CD\nJetzt: EF:01\n\n" +
                    "Wenn das erwartet ist (neues Zertifikat des Dienstes): Vergessen, dann erneut testen.",
            ),
            reported,
        )
    }

    @Test
    fun everyOtherFailureAndARefusalShowTheirText() {
        storeConnection()
        val group = opened()
        val shown = ConnectionFailure.entries.map { kind ->
            connection.connector.next = ConnectionTestResult.Failed(kind, if (kind == ConnectionFailure.ACCESS_DENIED) null else "d")
            group.testConnection()
            group.testResult.get()
        }
        connection.credentials.delete(PlaylistServiceConnectionService.ACCESS_KEY)
        group.testConnection()

        assertEquals(
            listOf(
                "Adresse ungültig: d", "Nicht erreichbar: d", "Zugangsschlüssel falsch", "Version des Playlistservice passt nicht: d",
                "Fehler des Playlistservice: d", "Unerwartete Antwort des Playlistservice: d",
            ),
            shown,
        )
        assertEquals("Der Zugangsschlüssel des Playlistservice fehlt oder ist ungültig.", group.testResult.get())
    }

    @Test
    fun savingStoresTheConnectionAfterTheSettingsAndATypedKeyOnly() {
        storeConnection(fingerprint = null)
        val model = model().apply { open() }
        model.playlistService.address.set("other.example.org")
        model.playlistService.fingerprint.set("EF:01")

        model.save()
        val keptKey = connection.credentials.load(PlaylistServiceConnectionService.ACCESS_KEY)
        model.playlistService.accessKey.set("typed-key")
        model.save()

        assertEquals(PlaylistServiceSettings(true, "other.example.org", "EF:01"), connection.settings.load())
        assertEquals("key-1" to "typed-key", keptKey to connection.credentials.load(PlaylistServiceConnectionService.ACCESS_KEY))
        assertEquals(listOf("connection", "saveConnection", "saveConnection"), connection.calls)
        assertEquals(listOf("settings", "saveSettings", "saveSettings"), settingsPort.calls)
        assertEquals(listOf("fx close", "fx close"), reported)
    }

    @Test
    fun refusedSettingsKeepTheConnectionUnsaved() {
        settingsPort.saveRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))
        val model = model().apply { open() }

        model.save()

        assertEquals(listOf("connection"), connection.calls)
    }

    @Test
    fun aRefusedConnectionNamesTheFieldAndKeepsTheDialogOpen() {
        val model = model().apply { open() }
        model.playlistService.enabled.set(true)
        model.playlistService.address.set(" ")

        model.save()

        assertEquals(listOf("fx Die Adresse des Playlistservice fehlt oder ist ungültig."), reported)
    }

    @Test
    fun aSuccessfulSaveTellsThatTheConnectionChangedOnce() {
        val model = model().apply { open() }
        model.onConnectionChanged = { reported += "$where changed" }

        model.save()
        model.playlistService.enabled.set(true)
        model.save()

        assertEquals(listOf("fx changed", "fx close", "fx Der Zugangsschlüssel des Playlistservice fehlt oder ist ungültig."), reported)
    }
}
