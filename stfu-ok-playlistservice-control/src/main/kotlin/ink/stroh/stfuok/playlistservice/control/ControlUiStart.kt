package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.tray.AwtAppTray
import ink.stroh.stfuok.tray.SniAppTray
import ink.stroh.stfuok.tray.SystemAppTray
import ink.stroh.stfuok.keys.FxStart
import ink.stroh.stfuok.tray.CloseBehaviour

import ink.stroh.stfuok.instance.ShowRequests
import ink.stroh.stfuok.notifications.DBusNotifier
import ink.stroh.stfuok.notifications.DesktopChoice
import ink.stroh.stfuok.notifications.DesktopMessage
import ink.stroh.stfuok.notifications.DesktopNotifier
import ink.stroh.stfuok.notifications.NoOpNotifier
import ink.stroh.stfuok.notifications.NotificationsSession
import ink.stroh.stfuok.notifications.TrayNotifier
import ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.Ticker
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.control.TextField
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.stereotype.Component
import java.awt.Desktop
import java.awt.EventQueue
import java.awt.GraphicsEnvironment
import java.awt.SystemTray
import java.net.URI
import java.nio.file.Path
import java.time.Clock
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.system.exitProcess

/**
 * The desktop start (DEC Q302, X8, PS7c): the window (a JavaFX Stage, AC2c P5), the tray icon and its menu,
 * the failed-task notices, the settings dialog. Off in tests (stfuok.control.ui.enabled=false); checked by hand (README).
 */
@Component
@ConditionalOnProperty("stfuok.control.ui.enabled", havingValue = "true", matchIfMissing = true)
class ControlUiStart(
    private val context: ConfigurableApplicationContext,
    private val texts: ControlTexts,
    private val errors: ErrorTexts,
    private val model: ControlModel,
    private val targets: () -> ServiceTarget,
    private val clients: ClientFactory,
    @Qualifier("controlWorker") private val worker: ExecutorService,
    private val ticker: Ticker,
    @Qualifier("controlFolder") private val folder: Path,
    private val settings: ControlSettingsFile,
    private val setups: ServiceSetups,
    private val key: OtherServiceKey,
    private val autostart: Autostart,
    private val clock: Clock,
) : ApplicationRunner {
    private val log = System.getLogger(ControlUiStart::class.java.name)

    /** AC4b P1, P2 (DEC X11): the chosen "Darstellung"; the palette follows it. */
    private val appearance = javafx.beans.property.SimpleObjectProperty(ink.stroh.stfuok.keys.Palettes.Choice.SYSTEM)
    private val osName = System.getProperty("os.name")

    override fun run(args: ApplicationArguments) {
        val hidden = Autostart.startsHidden(args.sourceArgs)
        FxStart().run { startOnFxThread(hidden) }
    }

    private fun startOnFxThread(hidden: Boolean) {
        // AC4 P1, P3, AC4b P2: the palette for the stored "Darstellung" and the system (Windows' high contrast wins) on
        // every window of the program.
        appearance.set(settings.load().appearance)
        ink.stroh.stfuok.keys.Palettes.install(ink.stroh.stfuok.keys.Palettes.forChoice(appearance))
        // AC4 P4: at 200 % the window's content scrolls instead of being cut.
        ink.stroh.stfuok.keys.Reflow.install()
        // BUG5a: no window opens larger than the usable area of its screen.
        ink.stroh.stfuok.keys.FitToScreen.install()
        val stage = Stage().apply {
            title = texts.text("window.title")
            width = 1000.0
            height = 700.0
            centerOnScreen()
        }
        val host = StageWindowHost(stage)
        val dialogs = ControlCloseDialogs(texts)
        val awtTray = AwtAppTray()
        val tray = SystemAppTray(osName.startsWith("Linux"), SniAppTray("stfu-ok-playlistservice-control"), awtTray)
        lateinit var shell: ControlShell
        val menu = TrayMenu(TrayMenu.Actions({ shell.open() }, model::start, model::stop, model::openLogs, { shell.quitProgram() }))
        val close = CloseBehaviour(folder, { texts.text("close.hint") }, { texts.text("close.question") }, { shell.trayShown && !settings.load().noTray }, dialogs::tell, dialogs::ask)
        shell = ControlShell(host, tray, menu, texts, { model.localActions.get() }, close) {
            context.close()
            exitProcess(0)
        }
        stage.setOnCloseRequest { event ->
            event.consume()
            shell.closeRequested()
        }
        model.localActions.addListener { _, _, _ -> tray.refreshMenu() }
        showView(stage)
        ControlWindow(host, ShowRequests.PROCESS)
        shell.start(hidden)
        FailureNotices(texts, errors, folder, clock, { targets().connection() }, clients, enabled = { !settings.load().noticesOff }, show = notifier(awtTray))
            .start(ticker)
    }

    private fun showView(stage: Stage) {
        val view = ControlView(
            ControlView.Context(texts, model, targets, clients, worker, FxExecutor, Executors.newVirtualThreadPerTaskExecutor(), clock.zone, ::browse, ticker, setupQuestion()),
        )
        view.askSetup = ::askSetup
        view.tellSetup = { text -> Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply { headerText = null }.show() }
        model.tell = { text -> Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).apply { headerText = null; title = texts.text("window.title") }.show() }
        model.ask = ::askOnFx
        view.keyNotStored = { key, text -> keyWarning(text, key) }
        view.onSettings = { openSettings(view) }
        stage.scene = Scene(view)
        view.open()
    }

    private fun openSettings(view: ControlView) {
        val other = OtherServiceModel(texts, errors, worker, FxExecutor, clients).apply {
            askTrust = ::askOnFx
            warn = { text -> Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply { headerText = null }.show() }
        }
        val command = Autostart.command(osName, Path.of(System.getProperty("java.home")), ServiceJar.own())
        val model = ControlSettingsModel(settings, key, other, autostart, command)
        val stage = Stage().apply { title = texts.text("settings.title") }
        val pane = ControlSettingsPane(texts, model).apply { onClose = stage::close }
        model.onError = { text -> Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply { headerText = null }.show() }
        val saved = model.onSaved
        model.onSaved = { stored ->
            saved(stored)
            appearance.set(stored.appearance)
            val locale = ControlTexts.languageAtStart(stored.language, java.util.Locale.getDefault())
            if (locale != view.locale) view.switchLanguage(locale) else view.reconnect()
        }
        stage.scene = Scene(pane)
        stage.show()
    }

    /** PS9 item 19: asked with the command the model's setup actions use. */
    private fun setupQuestion(): ConnectedSetupQuestion? =
        LocalService.setupCommand(settings.load(), osName)?.let { ConnectedSetupQuestion(setups.forThisComputer(), it) }

    private fun askSetup(question: String, choices: List<String>): ConnectedSetupQuestion.Choice? {
        val buttons = choices.map { ButtonType(it) }
        val chosen = Alert(Alert.AlertType.CONFIRMATION, question, *buttons.toTypedArray()).apply {
            headerText = null
            title = texts.text("window.title")
        }.showAndWait().orElse(null) ?: return null
        return ConnectedSetupQuestion.Choice.entries.getOrNull(buttons.indexOf(chosen))
    }

    private fun askOnFx(question: String): Boolean {
        val yes = ButtonType(texts.text("answer.yes"), ButtonBar.ButtonData.YES)
        val no = ButtonType(texts.text("answer.no"), ButtonBar.ButtonData.NO)
        return Alert(Alert.AlertType.CONFIRMATION, question, yes, no).apply { headerText = null; title = texts.text("window.title") }
            .showAndWait().orElse(no) == yes
    }

    private fun keyWarning(text: String, key: String) = Alert(Alert.AlertType.WARNING).apply {
        title = texts.text("window.title")
        headerText = null
        dialogPane.content = VBox(8.0, javafx.scene.control.Label(text).apply { isWrapText = true }, TextField(key).apply { isEditable = false })
    }.show()

    /** DEC E1: D-Bus on Linux, the tray icon on Windows and macOS, else nothing. */
    private fun notifier(tray: AwtAppTray): (String, String) -> Unit {
        val choice = DesktopChoice.choose(osName, GraphicsEnvironment.isHeadless(), SystemTray::isSupported, { NotificationsSession.open() }, log)
        val notifier: DesktopNotifier = when (choice) {
            is DesktopChoice.DBus -> DBusNotifier(choice.session.bus, Executors.newSingleThreadExecutor(), texts.text("window.title"))
            DesktopChoice.Tray -> TrayNotifier(tray, EventQueue::invokeLater, texts.text("window.title"))
            is DesktopChoice.None -> NoOpNotifier
        }
        return { title, text ->
            notifier.show({ DesktopMessage(title, text) }) { log.log(System.Logger.Level.WARNING, "A notice could not be shown: {0}", it.toString()) }
        }
    }

    private fun browse(address: String): Boolean = runCatching { Desktop.getDesktop().browse(URI(address)) }.isSuccess
}
