package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.playlistservice.window.PlaylistServiceWindow
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The program's view (DEC Q302): the state line with its actions and the PS7a window of the chosen service. */
class ControlViewTest {
    @TempDir
    lateinit var folder: Path

    private val direct = Executor { it.run() }
    private val service = FakePlaylistServiceClient(version = "1.2.3")
    private val ticker = ManualTicker()
    private val warned = mutableListOf<String>()

    private var target: ServiceTarget? = null

    private val setups = mutableListOf<ink.stroh.stfuok.playlistservice.setup.ServiceCommand>()
    private val notSetUp = object : ink.stroh.stfuok.playlistservice.setup.ServiceSetup {
        override fun state() = ink.stroh.stfuok.playlistservice.setup.SetupState(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE)
        override fun setUpUser(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = Result.success(Unit).also { setups += command }
        override fun removeUser() = Result.success(Unit)
        override fun start() = Result.success(Unit)
        override fun stop() = Result.success(Unit)
    }
    private var question: ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion? = null

    private val command = ink.stroh.stfuok.playlistservice.setup.ServiceCommand("java", "service.jar", "service")
    private var modelSetup: ink.stroh.stfuok.playlistservice.setup.ServiceSetup? = null

    private fun view(locale: Locale = Locale.GERMAN): ControlView {
        val target = { this.target ?: ServiceTarget.Local(folder) }
        val texts = ControlTexts(locale)
        val model = ControlModel(texts, direct, direct, ticker, target, clients = { service }, setup = modelSetup, command = { command }) {
            ServiceTarget.state(it) { service }
        }
        return ControlView(
            ControlView.Context(texts, model, target, { service }, direct, direct, direct, ZoneId.of("Europe/Berlin"), { true }, ticker, question),
        ).apply { keyNotStored = { key, _ -> warned += key } }
    }

    @Test
    fun theLocalServicesWindowIsShownWhenItRunsAndARenewedKeyNeedsNoStoring() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)

        val shown = FxThread.run {
            val view = view()
            view.open()
            val window = assertIs<PlaylistServiceWindow>(view.content.center)
            window.ask = { true }
            window.tell = {}
            window.renewKey.fire()
            listOf(view.state.text, window.statusState.text)
        }

        assertEquals(listOf("läuft (Version 1.2.3)", "Verbunden"), shown)
        assertEquals(emptyList(), warned)
    }

    @Test
    fun aLanguageChangeSwitchesTheProgramsTextsAndTheWindow() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)

        val shown = FxThread.run {
            val view = view()
            view.open()
            view.switchLanguage(Locale.ENGLISH)
            val window = assertIs<PlaylistServiceWindow>(view.content.center)
            listOf(view.start.text, view.state.text, window.statusState.text)
        }

        assertEquals(listOf("Start", "running (version 1.2.3)", "Connected"), shown)
    }

    @Test
    fun savedSettingsReconnectTheWindowWithTheNewService() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)

        val shown = FxThread.run {
            val view = view()
            view.open()
            target = ServiceTarget.Local(folder.resolve("none"))
            view.reconnect()
            listOf(view.locale.language, (view.content.center as javafx.scene.control.Label).text.startsWith("no playlist service"))
        }

        assertEquals(listOf<Any>("de", true), shown)
    }

    /** PS9 item 19 (DEC Q306): the local service that is not set up asks whether it should run as a user service. */
    @Test
    fun theLocalServiceThatIsNotSetUpAsksAndAUserServiceIsSetUp() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)
        val command = ink.stroh.stfuok.playlistservice.setup.ServiceCommand("/jdk/bin/java", "/opt/s.jar", folder.toString())
        question = ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion(notSetUp, command)
        val asked = mutableListOf<String>()

        FxThread.run {
            view().apply {
                askSetup = { text, choices -> asked += text + " " + choices.joinToString(); ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion.Choice.USER }
            }.open()
        }

        assertEquals(1, asked.size)
        assertEquals(true, asked.single().startsWith("Der Playlistservice auf diesem Computer läuft nicht als Dienst."), asked.single())
        assertEquals(true, asked.single().endsWith("Benutzerdienst, Systemdienst, Nein, Nicht mehr fragen"), asked.single())
        assertEquals(listOf(command), setups)
        assertEquals(true, service.stopped)
    }

    /** PS9 item 34: the menu "Dienst" shows the setup actions of the state and runs the chosen one. */
    @Test
    fun theServiceMenuShowsTheSetupActionsAndRunsTheChosenOne() {
        modelSetup = notSetUp

        val shown = FxThread.run {
            val view = view()
            view.open()
            val items = view.service.items.map { it.text }
            view.service.items.first().fire()
            listOf(view.service.text, view.service.isDisabled, items)
        }

        assertEquals(listOf<Any>("Dienst", false, listOf("Als Benutzerdienst einrichten", "Als Systemdienst einrichten")), shown)
        assertEquals(listOf(command), setups)
    }

    /** KB3 test 40: Strg+U starts a stopped service and stops a running one, Strg+D opens "Dienst", Strg+E "Einstellungen ...". */
    @Test
    fun theKeysOfTheControlProgram() {
        // "Dienst" is enabled only with setup actions to offer.
        modelSetup = notSetUp
        fun keys(): List<String> = FxThread.run {
            val view = view()
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(view); show() }
            try {
                view.open()
                ink.stroh.stfuok.keys.KeyProbe.run {
                    // Einstellungen is Cmd+, on macOS (shortcutMac), Strg+E elsewhere.
                    val settings = if (System.getProperty("os.name").startsWith("Mac")) javafx.scene.input.KeyCode.COMMA else javafx.scene.input.KeyCode.E
                    fired(stage.scene, shortcut(javafx.scene.input.KeyCode.U), shortcut(settings), shortcut(javafx.scene.input.KeyCode.D))
                } + "${view.service.isShowing}"
            } finally {
                stage.hide()
            }
        }

        val stopped = keys()
        Files.writeString(folder.resolve("access-key"), service.accessKey)
        val running = keys()

        assertEquals(listOf(listOf("start", "settings", "-", "true"), listOf("stop", "settings", "-", "true")), listOf(stopped, running))
    }

    /** AC3 test 3: the control program's window, with the local service's window in it. */
    @Test
    fun theWindowHasNoGapsForScreenReaders() {
        Files.writeString(folder.resolve("access-key"), service.accessKey)

        val gaps = FxThread.run {
            val view = view()
            view.open()
            accessibilityGaps(view)
        }

        assertEquals(emptyList(), gaps)
    }
}
