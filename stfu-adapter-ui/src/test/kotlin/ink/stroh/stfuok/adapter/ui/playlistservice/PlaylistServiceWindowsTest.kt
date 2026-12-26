package ink.stroh.stfuok.adapter.ui.playlistservice

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.settings.FakePlaylistServiceConnectionPort
import ink.stroh.stfuok.core.application.PlaylistServiceConnectionService
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.playlistservice.window.PlaylistServiceWindow
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.Labeled
import javafx.stage.Stage
import javafx.stage.Window
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS7b P7: "Verwalten" > "Playlistservice..." opens the PS7a window inside stfu-ok, or says it is not set up. */
class PlaylistServiceWindowsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val direct = Executor { it.run() }
    private val connection = FakePlaylistServiceConnectionPort()
    private val service = FakePlaylistServiceClient()
    private val stages = mutableListOf<Stage>()
    private val settingsOpenedOver = mutableListOf<Window?>()
    private var ticking = 0
    private val unstored = mutableListOf<String>()

    private val setups = mutableListOf<ink.stroh.stfuok.playlistservice.setup.ServiceCommand>()
    private val notSetUp = object : ink.stroh.stfuok.playlistservice.setup.ServiceSetup {
        override fun state() = ink.stroh.stfuok.playlistservice.setup.SetupState(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE)
        override fun setUpUser(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = Result.success(Unit).also { setups += command }
        override fun removeUser() = Result.success(Unit)
        override fun start() = Result.success(Unit)
        override fun stop() = Result.success(Unit)
    }
    private val setupCommand = ink.stroh.stfuok.playlistservice.setup.ServiceCommand("/jdk/bin/java", "/opt/s.jar", "/data")
    private val askedSetup = mutableListOf<String>()

    private val windows = PlaylistServiceWindows(
        connection = connection,
        messages = messages,
        views = FxmlViews(messages) { PlaylistServiceNotSetUpController() },
        core = direct,
        fx = direct,
        worker = direct,
        waiter = direct,
        zone = ZoneId.of("Europe/Berlin"),
        ticker = { _, _ -> ticking++; AutoCloseable { ticking-- } },
        browser = { true },
        openSettings = { settingsOpenedOver += it },
        clients = { service.withKey(it.accessKey) },
        stages = { Stage().also { stages += it } },
        keyNotStored = { key, text -> unstored += "$text | $key" },
        setupQuestion = ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion(notSetUp, setupCommand),
        askSetup = { text, _ -> askedSetup += text; ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion.Choice.USER },
    )

    private fun texts(node: Node): List<String> = listOfNotNull((node as? Labeled)?.text?.takeIf { it.isNotEmpty() }) +
        ((node as? Parent)?.childrenUnmodifiable?.flatMap(::texts) ?: emptyList())

    @Test
    fun withoutAConnectionTheWindowSaysItIsNotSetUpAndOpensTheSettings() {
        val shown = FxThread.run {
            windows.open(null)
            val stage = stages.single()
            val root = stage.scene.root
            val texts = texts(root)
            root.lookupAll(".button").map { it as Button }.single().fire()
            listOf(stage.title, stage.isShowing) + texts
        }

        assertEquals(listOf("Playlistservice", true, "Der Playlistservice ist nicht eingerichtet.", "Einstellungen öffnen"), shown)
        assertEquals(listOf<Window?>(stages.single()), settingsOpenedOver)
        FxThread.run { stages.forEach(Stage::close) }
    }

    private fun setUp(address: String = "playlists.example.org") {
        connection.settings.save(PlaylistServiceSettings(true, address, null))
        connection.credentials.save(PlaylistServiceConnectionService.ACCESS_KEY, service.accessKey)
    }

    @Test
    fun withAConnectionThePlaylistServiceWindowShowsItsAddressAndConnects() {
        setUp()

        val status = FxThread.run {
            windows.open(null)
            val window = assertIs<PlaylistServiceWindow>(stages.single().scene.root)
            listOf(window.statusAddress.text, window.statusState.text, stages.single().isShowing)
        }

        assertEquals(listOf("playlists.example.org", "Verbunden", true), status)
        FxThread.run { stages.forEach(Stage::close) }
    }

    @Test
    fun openingAgainKeepsTheOneWindow() {
        val showing = FxThread.run {
            windows.open(null)
            windows.open(null)
            stages.map { it.isShowing }
        }

        assertEquals(listOf(true), showing)
        assertEquals(listOf("clientSettings"), connection.calls)
        FxThread.run { stages.forEach(Stage::close) }
    }

    @Test
    fun closingTheWindowStopsItsRefreshAndTheNextOpenBuildsItAgain() {
        setUp()

        val (open, closed) = FxThread.run {
            windows.open(null)
            val open = ticking
            stages.single().close()
            open to ticking
        }
        FxThread.run { windows.open(null) }

        assertEquals(1 to 0, open to closed)
        assertEquals(listOf(false, true), stages.map { it.isShowing })
        FxThread.run { stages.forEach(Stage::close) }
    }

    private fun renewKey() = FxThread.run {
        windows.open(null)
        val window = stages.last().scene.root as PlaylistServiceWindow
        window.ask = { true }
        window.tell = {}
        window.renewKey.fire()
        stages.last().close()
    }

    @Test
    fun aRenewedKeyIsStoredAndShownOnceWhenTheStoreRefusesIt() {
        setUp()

        renewKey()
        val first = service.accessKey
        val stored = connection.credentials.load(PlaylistServiceConnectionService.ACCESS_KEY)
        connection.storeRefuses = true
        renewKey()

        assertEquals(first, stored)
        assertEquals(first, connection.credentials.load(PlaylistServiceConnectionService.ACCESS_KEY))
        assertEquals(listOf("storeRenewedKey", "storeRenewedKey"), connection.calls.filter { it == "storeRenewedKey" })
        assertEquals(
            listOf("Der neue Zugangsschlüssel konnte nicht gespeichert werden. Bitte kopieren und aufbewahren: | ${service.accessKey}"),
            unstored,
        )
    }

    @Test
    fun theWarningShowsTheKeyInAFieldThatCannotBeEdited() {
        val field = FxThread.run {
            val alert = PlaylistServiceWindows.keyWarning(messages, "the text", "new-key")
            alert.dialogPane.content.lookup(".text-field") as javafx.scene.control.TextField
        }

        assertEquals("new-key" to false, field.text to field.isEditable)
    }

    @Test
    fun aLanguageChangeSwitchesTheOpenWindowAndItsTitle() {
        val notSetUp = FxThread.run {
            windows.open(null)
            messages.switchTo(UiLanguage("en"))
            val stage = stages.single()
            listOf(stage.title) + texts(stage.scene.root).also { stage.close() }
        }
        setUp()
        val connected = FxThread.run {
            windows.open(null)
            messages.switchTo(UiLanguage("de"))
            val stage = stages.last()
            listOf(stage.title, (stage.scene.root as PlaylistServiceWindow).statusState.text).also { stage.close() }
        }

        assertEquals(listOf("Playlist service", "The playlist service is not set up.", "Open the settings"), notSetUp)
        assertEquals(listOf("Playlistservice", "Verbunden"), connected)
    }

    @Test
    fun aSavedConnectionBuildsTheOpenWindowAgainAndLeavesAClosedOneClosed() {
        val rebuilt = FxThread.run {
            windows.open(null)
            setUp()
            windows.connectionChanged()
            val root = stages.single().scene.root
            stages.single().close()
            windows.connectionChanged()
            root
        }

        assertIs<PlaylistServiceWindow>(rebuilt)
        assertEquals(1, stages.size)
        assertEquals(listOf("clientSettings", "clientSettings"), connection.calls)
    }

    /** PS9 item 20 (DEC Q306): a service on this computer that is not set up asks; another computer never does. */
    @Test
    fun aServiceOnThisComputerAsksWhetherItShouldRunAsAUserService() {
        setUp(address = "pi.local")
        FxThread.run { windows.open(null); stages.last().close() }
        val remote = askedSetup.toList()
        setUp(address = "localhost")

        FxThread.run { windows.open(null); stages.last().close() }

        assertEquals(emptyList(), remote)
        assertEquals(1, askedSetup.size)
        assertEquals(listOf(setupCommand), setups)
        assertEquals(true, service.stopped)
    }

    /** KB3 tests 15 and 16: "nicht eingerichtet": Enter and Strg+E "Einstellungen öffnen", Esc closes the window. */
    @Test
    fun theKeysOfTheNotSetUpView() {
        val shown = FxThread.run {
            windows.open(null)
            val stage = stages.single()
            val keys = ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                fired(stage.scene, key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.E))
            }
            ink.stroh.stfuok.adapter.ui.keys.Keys.press(stage.scene.root, javafx.scene.input.KeyCode.ESCAPE)
            keys + "${stage.isShowing}"
        }

        assertEquals(listOf("Einstellungen öffnen", "Einstellungen öffnen", "false"), shown)
        FxThread.run { stages.forEach(Stage::close) }
    }
}
