package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.keys.Questions
import ink.stroh.stfuok.adapter.ui.account.AccountModel
import ink.stroh.stfuok.adapter.ui.account.Browser
import ink.stroh.stfuok.keys.EscapeLeavesTextFields
import ink.stroh.stfuok.keys.FirstMenu
import ink.stroh.stfuok.keys.MenuKeys
import ink.stroh.stfuok.adapter.ui.run.UploadsMenu
import ink.stroh.stfuok.core.domain.SignInKind
import javafx.application.Platform
import javafx.fxml.FXML
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import java.util.ResourceBundle
import javafx.scene.control.Hyperlink
import javafx.scene.control.Label
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.event.EventHandler
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.input.KeyEvent
import javafx.stage.Window

/**
 * Controller of the main view (DEC Q146, Q148, O1, O7), a Spring prototype: the menu bar with the account entries
 * and the status bar. [signIn] opens the sign-in dialog of a kind over the given window; [exit] closes the app like
 * closing the window; [settings] opens the settings dialog over the given window (DEC P6); [paths] the paths dialog (DEC Q161); [templates] the templates window (DEC Q171); [playlists] the playlists dialog (DEC Q193); [showInfo] shows title and text, by default in an information dialog.
 */
class MainController(
    private val account: AccountModel,
    private val signIn: (SignInKind, Window?) -> Unit,
    private val browser: Browser,
    private val exit: () -> Unit,
    private val settings: (Window?) -> Unit,
    private val paths: (Window?) -> Unit = {},
    private val templates: (Window?) -> Unit = {},
    private val templateBin: (Window?) -> Unit = {},
    private val playlists: (Window?) -> Unit = {},
    /** PS7b P7: the playlist service window (DEC Q272, Q289); it needs no channel. */
    private val playlistService: (Window?) -> Unit = {},
    private val releaseNotes: (Window?) -> Unit = {},
    /** KB3 part E: the overview "Tastenkürzel". */
    private val shortcuts: (Window?) -> Unit = {},
    /** The start steps that need the UI (DEC W3: release notes at start, then the update check). */
    private val started: (Window?) -> Unit = {},
    /** Asks before "Beenden" while uploads run (DEC Q226); null ends at once. */
    private val quitting: QuitModel? = null,
    private val confirm: ((String, String) -> Boolean)? = null,
    /** Opens the logs folder (U47, DEC Q227); calls `failed` when it cannot. */
    private val logs: (failed: () -> Unit) -> Unit = {},
    private val showInfo: (String, String) -> Unit = { title, text ->
        Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).apply {
            this.title = title
            headerText = null
        }.show()
    },
    /** The operating system (os.name): the shortcuts differ on macOS (KB2 P5, DEC Q333 a). */
    private val os: String = System.getProperty("os.name"),
) {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var menuBar: MenuBar
    @FXML lateinit var settingsItem: MenuItem
    @FXML lateinit var channelSignInItem: MenuItem
    @FXML lateinit var channelSignOutItem: MenuItem
    @FXML lateinit var templateBinItem: MenuItem
    @FXML lateinit var templatesItem: MenuItem
    @FXML lateinit var pathsItem: MenuItem
    @FXML lateinit var playlistsItem: MenuItem
    @FXML lateinit var mailSignInItem: MenuItem
    @FXML lateinit var mailSignOutItem: MenuItem
    @FXML lateinit var channelLink: Hyperlink
    @FXML lateinit var openChannelItem: MenuItem
    @FXML lateinit var mailStatus: Label
    @FXML lateinit var tabs: javafx.scene.control.TabPane
    @FXML lateinit var queueController: ink.stroh.stfuok.adapter.ui.queue.QueueController
    @FXML lateinit var addVideosItem: MenuItem
    @FXML lateinit var clearQueueItem: MenuItem
    @FXML lateinit var queueItem: MenuItem
    @FXML lateinit var finishItem: MenuItem
    @FXML lateinit var autoUploaderItem: MenuItem
    @FXML lateinit var startTimesItem: MenuItem
    @FXML lateinit var allItem: MenuItem
    @FXML lateinit var programsItem: MenuItem
    @FXML lateinit var cancelShutdownItem: MenuItem
    @FXML lateinit var endActionMenu: Menu
    @FXML lateinit var waitForProgramsItem: javafx.scene.control.CheckMenuItem

    @FXML
    fun initialize() {
        channelSignInItem.disableProperty().bind(account.channelSignInEnabled.not())
        channelSignOutItem.disableProperty().bind(account.channelSignOutEnabled.not())
        templatesItem.disableProperty().bind(account.channelSignOutEnabled.not())
        templateBinItem.disableProperty().bind(account.channelSignOutEnabled.not())
        pathsItem.disableProperty().bind(account.channelSignOutEnabled.not())
        playlistsItem.disableProperty().bind(account.channelSignOutEnabled.not())
        mailSignInItem.disableProperty().bind(account.mailSignInEnabled.not())
        mailSignOutItem.disableProperty().bind(account.mailSignOutEnabled.not())
        channelLink.textProperty().bind(account.channelText)
        channelLink.disableProperty().bind(account.channelLink.isEmpty)
        openChannelItem.disableProperty().bind(account.channelLink.isEmpty)
        mailStatus.textProperty().bind(account.mailText)
        // DEC Q333 a: Einstellungen on Cmd+, as usual on macOS; Strg+E (main.fxml) elsewhere.
        if (os.startsWith("Mac")) settingsItem.accelerator = KeyCodeCombination(KeyCode.COMMA, KeyCombination.SHORTCUT_DOWN)
        val keys = MenuKeys(resources.locale ?: java.util.Locale.ROOT, os)
        entries(menuBar.menus).forEach { item -> item.accelerator?.let { item.accelerator = keys.named(it) } }
        account.onInfo = showInfo
        queueController.runControlController.attach(
            UploadsMenu(addVideosItem, clearQueueItem, queueItem, finishItem, autoUploaderItem, startTimesItem, allItem, programsItem, cancelShutdownItem, endActionMenu, waitForProgramsItem),
        )
        account.start()
        // A language switch builds a new main view (DEC X5); the old one stops following the events.
        menuBar.sceneProperty().addListener { _, old, scene ->
            old?.removeEventFilter(KeyEvent.KEY_PRESSED, openFirstMenu)
            old?.removeEventFilter(KeyEvent.KEY_PRESSED, switchTabs)
            old?.let(EscapeLeavesTextFields::uninstall)
            scene?.addEventFilter(KeyEvent.KEY_PRESSED, openFirstMenu)
            scene?.addEventFilter(KeyEvent.KEY_PRESSED, switchTabs)
            scene?.let(EscapeLeavesTextFields::install)
            if (scene == null) account.stop()
        }
        // BUG6 (DEC "Answers to the BUG6 questions"): the start steps' windows are modal over the shown main window.
        mainWindowShowing.addListener(object : javafx.beans.value.ChangeListener<Boolean?> {
            override fun changed(value: javafx.beans.value.ObservableValue<out Boolean?>, was: Boolean?, now: Boolean?) {
                if (now != true) return
                mainWindowShowing.removeListener(this)
                started(menuBar.scene.window)
            }
        })
    }

    private val mainWindowShowing by lazy { menuBar.sceneProperty().flatMap { it.windowProperty() }.flatMap { it.showingProperty() } }

    /**
     * DEC Q262 a: F10 opens the first menu on every system (JavaFX itself only marks it, and not on macOS), with the
     * focus on its first entry for screen readers (BUG3a, DEC Q382 b).
     */
    private val openFirstMenu = EventHandler<KeyEvent> { event ->
        if (event.code == KeyCode.F10 && !event.isShiftDown && !event.isControlDown && !event.isAltDown && !event.isMetaDown) {
            FirstMenu.open(menuBar)
            event.consume()
        }
    }

    /** DEC Q337 a: Strg+PageDown / Strg+PageUp show the next / previous tab, also where a list would take the keys. */
    private val switchTabs = EventHandler<KeyEvent> { event ->
        val shortcutOnly = event.isShortcutDown && !event.isShiftDown && !event.isAltDown
        if (shortcutOnly && event.code == KeyCode.PAGE_DOWN) {
            tabs.selectionModel.selectNext()
            event.consume()
        } else if (shortcutOnly && event.code == KeyCode.PAGE_UP) {
            tabs.selectionModel.selectPrevious()
            event.consume()
        }
    }

    private fun entries(items: List<MenuItem>): List<MenuItem> = items.flatMap { if (it is Menu) entries(it.items) else listOf(it) }

    @FXML fun quit() {
        val model = quitting ?: return exit()
        val ask = confirm ?: ::askToQuit
        model.quit(ask = { ask(resources.getString("main.quit.title"), resources.getString("main.quit.question")) }, exit = exit)
    }

    /** By default a warning dialog with "Ja" and "Nein" (old W1); "Nein" on Enter and Esc (DEC Q341 a). */
    private fun askToQuit(title: String, text: String): Boolean =
        Questions.yesNo(Alert.AlertType.WARNING, title, text, resources.getString("main.quit.yes"), resources.getString("main.quit.no")).ask()

    @FXML fun openSettings() = settings(menuBar.scene?.window)

    /** "Verwalten" > "Templates..." (DEC Q171), only with a connected channel. */
    @FXML fun openTemplates() = templates(menuBar.scene?.window)

    /** "Verwalten" > "Template-Papierkorb..." (owner request, DEC Q237). */
    @FXML fun openTemplateBin() = templateBin(menuBar.scene?.window)

    /** "Hilfe / Support" > "Logverzeichnis öffnen" (U47, DEC Q227). */
    @FXML fun openLogs() = logs { Platform.runLater { showInfo(resources.getString("main.logs.title"), resources.getString("main.logs.failed")) } }

    /** "Hilfe" > "Neue Funktionen" (old W12, DEC W3). */
    @FXML fun openReleaseNotes() = releaseNotes(menuBar.scene?.window)

    @FXML fun openShortcuts() = shortcuts(menuBar.scene?.window)

    /** "Verwalten" > "Pfade..." (DEC Q161), only with a connected channel. */
    @FXML fun openPaths() = paths(menuBar.scene?.window)

    /** "Verwalten" > "Playlists..." (DEC Q193), only with a connected channel. */
    @FXML fun openPlaylists() = playlists(menuBar.scene?.window)

    /** "Verwalten" > "Playlistservice..." (PS7b P7). */
    @FXML fun openPlaylistService() = playlistService(menuBar.scene?.window)

    /** KB2 P9: F6, F7, F8 show the tabs Warteschlange, Zu überwachende Pfade and the archive. */
    @FXML fun showQueueTab() = tabs.selectionModel.select(0)

    @FXML fun showPathsTab() = tabs.selectionModel.select(1)

    @FXML fun showArchiveTab() = tabs.selectionModel.select(2)

    @FXML fun openChannel() = browser.open(account.channelLink.get()) {}

    @FXML fun signInChannel() = signIn(SignInKind.CHANNEL, menuBar.scene?.window)

    @FXML fun signOutChannel() = account.signOut()

    @FXML fun signInMail() = signIn(SignInKind.MAIL, menuBar.scene?.window)

    @FXML fun signOutMail() = account.signOutMail()
}
