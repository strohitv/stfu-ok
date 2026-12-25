package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.api.SettingsJson
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7a items 16-18, P7 (DEC Q309): the tab "Einstellungen". */
class SettingsModelTest {
    private val fake = FakePlaylistServiceClient()

    /** The fake, recording the changes sent and saying the log level is overridden at the next start. */
    private val client = object : PlaylistServiceClient by fake {
        val changes = mutableListOf<SettingsChangeJson>()

        override fun settings(): ClientResult<SettingsJson> = overridden(fake.settings())

        override fun changeSettings(change: SettingsChangeJson): ClientResult<SettingsJson> =
            overridden(fake.changeSettings(change)).also { changes += change }

        private fun overridden(result: ClientResult<SettingsJson>) =
            (result as? ClientResult.Success)?.let { ClientResult.Success(it.value.copy(logLevelOverridden = true)) } ?: result
    }
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val texts = WindowTexts(Locale.GERMAN)
    private val connection = ConnectionModel(fake, "pi.local", texts, worker, fx)
    private val renewed = mutableListOf<String>()
    private val model = SettingsModel(client, texts, worker, fx, connection, onAccessKeyRenewed = { renewed += it })
    private val errors = mutableListOf<String>()

    init {
        model.onError = { errors += it }
    }

    @Test
    fun theSettingsAreShownWithTheirHintsAndSavingSendsOnlyTheChangedFields() {
        model.load()
        settle(worker, fx)
        assertEquals(listOf("INFO", "ASK"), listOf(model.logLevel.get(), model.setupQuestion.get()))
        assertEquals("Ein Startargument oder eine Umgebungsvariable gibt beim nächsten Start einen anderen Wert vor.", model.logLevelHint.get())
        assertEquals("", model.setupQuestionHint.get())

        model.logLevel.set("DEBUG")
        model.save()
        settle(worker, fx)
        assertEquals(listOf(SettingsChangeJson(logLevel = "DEBUG")), client.changes)
        assertEquals("DEBUG", model.logLevel.get())

        model.logLevel.set("LOUD")
        model.save()
        settle(worker, fx)
        assertEquals(1, errors.size)
        assertEquals("LOUD", model.logLevel.get())
    }

    @Test
    fun aNewAccessKeyIsCreatedAfterTheQuestionAndHandedToTheHostOnce() {
        val infos = mutableListOf<String>()
        model.onInfo = { infos += it }
        model.confirm = { false }
        model.renewAccessKey()
        settle(worker, fx)
        assertEquals(emptyList(), renewed)

        model.confirm = { it == "Einen neuen Zugangsschlüssel erstellen? Der bisherige gilt dann sofort nicht mehr." }
        model.renewAccessKey()
        settle(worker, fx)

        assertEquals(listOf(fake.accessKey), renewed)
        assertEquals(listOf("Der neue Zugangsschlüssel ist gespeichert. Andere Programme, die den Playlistservice nutzen, brauchen ihn auch."), infos)
    }

    @Test
    fun aFailedRenewalShowsItsTextAndCallsNoCallback() {
        model.confirm = { true }
        fake.failNext(ClientError.Unreachable("refused"))

        model.renewAccessKey()
        settle(worker, fx)

        assertEquals(emptyList(), renewed)
        assertEquals(listOf("Nicht erreichbar (refused)"), errors)
    }
}
