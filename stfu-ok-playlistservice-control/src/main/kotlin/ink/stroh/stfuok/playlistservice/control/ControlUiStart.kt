package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.instance.ShowRequests
import ink.stroh.stfuok.notifications.DBusNotifier
import ink.stroh.stfuok.notifications.DesktopChoice
import ink.stroh.stfuok.notifications.DesktopMessage
import ink.stroh.stfuok.notifications.DesktopNotifier
import ink.stroh.stfuok.notifications.NoOpNotifier
import ink.stroh.stfuok.notifications.NotificationsSession
import ink.stroh.stfuok.notifications.TrayNotifier
import ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion
import ink.stroh.stfuok.playlistservice.setup.ServiceCommand
import ink.stroh.stfuok.playlistservice.setup.ServiceSetup
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.Ticker
import javafx.application.Platform
import javafx.embed.swing.JFXPanel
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
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.net.URI
import java.nio.file.Path
import java.time.Clock
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.swing.JFrame
import javax.swing.JOptionPane
import kotlin.system.exitProcess

/**
 * The desktop start (DEC Q302, X8, PS7c): the window (Swing frame with JavaFX content), the tray icon and its menu,
 * the failed-task notices, the settings dialog. Off in tests (stfu.control.ui.enabled=false); checked by hand (README).
 */
@Component
@ConditionalOnProperty("stfu.control.ui.enabled", havingValue = "true", matchIfMissing = true)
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
    private val key: OtherServiceKey,
    private val autostart: Autostart,
    private val clock: Clock,
) : ApplicationRunner {
    private val log = System.getLogger(ControlUiStart::class.java.name)
    private val osName = System.getProperty("os.name")

    override fun run(args: ApplicationArguments) {
        val hidden = Autostart.startsHidden(args.sourceArgs)
        EventQueue.invokeLater { startOnEventThread(hidden) }
    }

    private fun startOnEventThread(hidden: Boolean) {
        val frame = JFrame(texts.text("window.title")).apply {
            defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE
            setSize(1000, 700)
            setLocationRelativeTo(null)
        }
        val panel = JFXPanel()
        frame.contentPane.add(panel)
        Platform.setImplicitExit(false)
        val host = SwingWindowHost(frame)
        val tray = AwtControlTray()
        lateinit var shell: ControlShell
        val menu = TrayMenu(TrayMenu.Actions({ shell.open() }, model::start, model::stop, model::openLogs, { shell.quitProgram() }))
        val close = CloseBehaviour(texts, folder, { SystemTray.isSupported() && !settings.load().noTray }, ::tellOnEventThread, ::askOnEventThread)
        shell = ControlShell(host, tray, menu, texts, { model.localActions.get() }, close) {
            context.close()
            exitProcess(0)
        }
        frame.addWindowListener(object : WindowAdapter() {
            override fun windowClosing(event: WindowEvent) = shell.closeRequested()
        })
        model.localActions.addListener { _, _, _ -> tray.refreshMenu() }
        Platform.runLater { showView(panel) }
        ControlWindow(host, ShowRequests.PROCESS)
        shell.start(hidden)
        FailureNotices(texts, errors, folder, clock, { targets().connection() }, clients, enabled = { !settings.load().noticesOff }, show = notifier(tray))
            .start(ticker)
    }

    private fun showView(panel: JFXPanel) {
        val view = ControlView(
            ControlView.Context(texts, model, targets, clients, worker, FxExecutor, Executors.newVirtualThreadPerTaskExecutor(), clock.zone, ::browse, ticker, setupQuestion()),
        )
        view.askSetup = ::askSetup
        view.tellSetup = { text -> Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply { headerText = null }.show() }
        model.tell = { text -> Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).apply { headerText = null; title = texts.text("window.title") }.show() }
        model.ask = ::askOnFx
        view.keyNotStored = { key, text -> keyWarning(text, key) }
        view.onSettings = { openSettings(view) }
        panel.scene = Scene(view)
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
            val locale = ControlTexts.languageAtStart(stored.language, java.util.Locale.getDefault())
            if (locale != view.locale) view.switchLanguage(locale) else view.reconnect()
        }
        stage.scene = Scene(pane)
        stage.show()
    }

    /** PS9 item 19: the service JAR as for "Starten", the folder of the service on this computer. */
    private fun setupQuestion(): ConnectedSetupQuestion? {
        val stored = settings.load()
        val jar = ServiceJar.find(stored.serviceJar, ServiceJar.own()) ?: return null
        val folder = LocalService.folder(stored.serviceFolder, osName, System.getProperty("user.home"), System.getenv())
        val java = Path.of(System.getProperty("java.home"), "bin", if (osName.lowercase().startsWith("windows")) "javaw.exe" else "java")
        return ConnectedSetupQuestion(ServiceSetup.forThisComputer(), ServiceCommand(java.toString(), jar.toString(), folder.toString()))
    }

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

    private fun tellOnEventThread(text: String) = JOptionPane.showMessageDialog(null, text, texts.text("window.title"), JOptionPane.INFORMATION_MESSAGE)

    private fun askOnEventThread(question: String): CloseBehaviour.Choice {
        val options = arrayOf(texts.text("close.background"), texts.text("close.quit"))
        val chosen = JOptionPane.showOptionDialog(null, question, texts.text("window.title"), JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0])
        return if (chosen == 1) CloseBehaviour.Choice.QUIT else CloseBehaviour.Choice.BACKGROUND
    }

    /** DEC E1: D-Bus on Linux, the tray icon on Windows and macOS, else nothing. */
    private fun notifier(tray: AwtControlTray): (String, String) -> Unit {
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
