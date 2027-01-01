package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.adapter.ui.archive.ArchiveController
import ink.stroh.stfuok.adapter.ui.archive.fakeArchiveController
import ink.stroh.stfuok.adapter.ui.paths.PathsController
import ink.stroh.stfuok.adapter.ui.paths.fakePathsController
import ink.stroh.stfuok.adapter.ui.account.AccountModel
import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort
import ink.stroh.stfuok.adapter.ui.queue.QueueController
import ink.stroh.stfuok.adapter.ui.speedlimit.FakeBandwidthLimitPort
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitModel
import ink.stroh.stfuok.adapter.ui.queue.QueueListModel
import ink.stroh.stfuok.adapter.ui.queue.UploadItemPresenter
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.testkit.MutableClock
import javafx.scene.Parent
import javafx.scene.control.Hyperlink
import javafx.scene.control.Labeled
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.SeparatorMenuItem
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The main view's menu bar and status bar (DEC Q146, Q148, O1, O7). */
class MainControllerTest {
    init {
        // BUG3a: the menu lead-in one pulse later, so that the next FxThread.run sees it (in the app: 150 ms later).
        ink.stroh.stfuok.keys.AccessibleViews.leadInLater = javafx.application.Platform::runLater
    }

    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "Strohi"), authorized = true)), null)
    }
    private val accountEvents = FakeEventPort()
    private val actions = mutableListOf<String>()
    private val starts = mutableListOf<javafx.stage.Window?>()
    private var logsFail = false
    private var os = "Linux"
    private val runEvents = FakeEventPort()
    private val runs = ink.stroh.stfuok.adapter.ui.run.RecordingRunControl()
    private val views = FxmlViews(messages) { type ->
        when (type) {
            SpeedLimitController::class.java -> SpeedLimitController(SpeedLimitModel(FakeBandwidthLimitPort(), messages, now, now)) {}
            ink.stroh.stfuok.adapter.ui.run.RunControlController::class.java -> ink.stroh.stfuok.adapter.ui.run.RunControlController(
                ink.stroh.stfuok.adapter.ui.run.RunControlModel(accounts, runs, FakeQueuePort(), runEvents, messages, java.time.ZoneOffset.UTC, now, now),
                startTimes = { _, _ -> actions += "startTimes" },
                processes = { _, _, _ -> actions += "processes" },
                addVideos = { actions += "addVideos" },
                confirm = { title, _ -> actions += "confirm $title"; false },
            )
            PathsController::class.java -> fakePathsController(messages, now)
            ArchiveController::class.java -> fakeArchiveController(messages, now)
            QueueController::class.java -> QueueController(
                QueueListModel(FakeQueuePort(), FakeEventPort(), UploadItemPresenter(messages, MutableClock()), messages, now, now),
                messages,
            )
            else -> MainController(
                AccountModel(accounts, accountEvents, messages, now, now),
                signIn = { kind, _ -> actions += "sign in $kind" },
                browser = { address, _ -> actions += "browse $address" },
                exit = { actions += "exit" },
                settings = { actions += "settings" },
                paths = { actions += "paths" },
                templates = { actions += "templates" },
                templateBin = { actions += "templateBin" },
                playlists = { actions += "playlists" },
                playlistService = { actions += "playlistService" },
                releaseNotes = { actions += "releaseNotes" },
                shortcuts = { actions += "shortcuts" },
                started = { starts += it },
                quitting = QuitModel(runs, now, now),
                logs = { failed -> actions += "logs"; if (logsFail) failed() },
                confirm = { title, text -> actions += "confirm $title | $text"; false },
                showInfo = { title, _ -> actions += "info $title" },
                os = os,
            )
        }
    }

    private fun Menu.describe(): List<String> = items.flatMap { item ->
        if (item is SeparatorMenuItem) listOf("---") else if (item is Menu) listOf(item.text + ":") + item.describe().map { "  $it" } else listOf(item.text + if (item.isDisable) " (aus)" else "")
    }

    /** KB2 P1 (DEC Q262 a, Q338 a): the menus and entries in their order, and today's enabling of the account entries. */
    @Test
    fun theMenuBarHasTheRegroupedMenusWithTheAccountEntriesEnabledAsBefore() {
        val menus = FxThread.run {
            val bar = views.load("main").lookup(".menu-bar") as MenuBar
            bar.menus.map { menu -> menu.text to menu.describe() }
        }

        assertEquals(
            listOf(
                "Datei" to listOf("Einstellungen...", "Mailversand:", "  Anmelden mit Google", "  Abmelden (aus)", "---", "Beenden"),
                "Kanal" to listOf(
                    "Youtube-Account:", "  Anmelden mit Google (aus)", "  Verbindung lösen", "Kanal öffnen", "---", "Playlists...", "Playlistservice...",
                ),
                "Templates" to listOf("Templates...", "Template-Papierkorb...", "Pfade...", "---", "Zu überwachende Pfade anzeigen"),
                "Uploads" to listOf(
                    "Videos hinzufügen...", "Warteschlange leeren...", "---",
                    "Warteschlange starten", "Nach dem aktuellen Upload beenden", "AutoUploader starten", "AutoUploader mit Startzeiten...", "Alles starten", "---",
                    "Am Ende:", "  Nichts tun", "  Programm schließen", "  Herunterfahren", "  Befehl ausführen", "  Skript ausführen",
                    "Programmenden abwarten", "Programme wählen...", "Herunterfahren abbrechen", "---",
                    "Warteschlange anzeigen", "Videos, die nicht hochgeladen werden sollen, anzeigen",
                ),
                "Hilfe / Support" to listOf("Tastenkürzel", "Neue Funktionen", "Logverzeichnis öffnen"),
            ),
            menus.map { (menu, entries) -> menu to if (menu == "Uploads") entries.map { it.removeSuffix(" (aus)") } else entries },
        )
    }

    /** DEC Q146, O4, P6, KB2 P4: each entry calls its action, the Uploads entries those of their buttons; signing out informs; "Beenden" closes the app. */
    @Test
    fun theMenuEntriesCallTheirActions() {
        accounts.overview = accounts.overview.copy(mailLogin = "me@example.org")
        FxThread.run {
            val bar = views.load("main").lookup(".menu-bar") as MenuBar
            fun all(items: List<MenuItem>): List<MenuItem> = items.flatMap { if (it is Menu) all(it.items) else listOf(it) }
            // The radio and check entries are choices, not commands (KB2 tests 14, 15).
            all(bar.menus.flatMap { it.items }).filter { it !is javafx.scene.control.RadioMenuItem && it !is javafx.scene.control.CheckMenuItem }.forEach { it.fire() }
        }

        assertEquals(
            listOf(
                "settings", "sign in MAIL", "info Mailversand abgemeldet", "exit", "sign in CHANNEL", "info Verbindung getrennt!",
                "browse https://www.youtube.com/channel/UC1", "playlists", "playlistService", "templates", "templateBin", "paths",
                "addVideos", "confirm Warteschlange wirklich leeren?", "startTimes", "processes", "shortcuts", "releaseNotes", "logs",
            ),
            actions,
        )
        assertEquals(listOf("signOutMail", "signOut UC1"), accounts.calls.filter { it.startsWith("signOut") })
        assertEquals(
            listOf(
                "startQueue NOTHING []", "finishThenStop", "startAutoUploader NOTHING [] queue=false ignored=[] options=[]",
                "startAutoUploader NOTHING [] queue=true ignored=[] options=[]", "cancelEndAction",
            ),
            runs.calls,
        )
    }

    /** KB2 P12: every text of the main view has an English text of its own (a missing one would show the German base). */
    @Test
    fun everyTextOfTheMainViewHasAnEnglishText() {
        val keys = Regex("text=\"%([^\"]+)\"").findAll(MainControllerTest::class.java.getResource("/ui/main.fxml")!!.readText()).map { it.groupValues[1] }.toSet()
        val english = java.util.Properties().apply { MainControllerTest::class.java.getResourceAsStream("/i18n/messages_en.properties")!!.reader(Charsets.UTF_8).use(::load) }

        assertEquals(emptySet(), keys - english.stringPropertyNames(), "keys without an English text")
        assertEquals(true, keys.size > 30, "the menu's keys were found")
    }

    private fun MenuBar.leaves(): List<MenuItem> {
        fun all(items: List<MenuItem>): List<MenuItem> = items.flatMap { if (it is Menu) listOf(it) + all(it.items) else listOf(it) }
        return all(menus.flatMap { it.items }).filter { it !is SeparatorMenuItem }
    }

    /** KB2 test 4, table 12-shortcuts.md section 2: the entries with a shortcut have it, the others have none. */
    @Test
    fun theEntriesHaveTheShortcutsOfTheTable() {
        val keys = FxThread.run {
            (views.load("main").lookup(".menu-bar") as MenuBar).leaves().filter { it.accelerator != null }.associate { it.text to it.accelerator.name }
        }

        assertEquals(
            mapOf(
                "Einstellungen..." to "Shortcut+E", "Beenden" to "Shortcut+Q", "Playlists..." to "Shortcut+P", "Playlistservice..." to "Shortcut+D",
                "Templates..." to "Shortcut+T", "Pfade..." to "Shortcut+O", "Zu überwachende Pfade anzeigen" to "F7",
                "Videos hinzufügen..." to "Shortcut+N", "Warteschlange leeren..." to "Shortcut+L", "Warteschlange starten" to "Shortcut+U",
                "Nach dem aktuellen Upload beenden" to "Shortcut+F", "AutoUploader starten" to "Shortcut+G", "Herunterfahren abbrechen" to "Esc",
                "Warteschlange anzeigen" to "F6", "Videos, die nicht hochgeladen werden sollen, anzeigen" to "F8", "Tastenkürzel" to "F1",
            ),
            keys,
        )
    }

    /** KB2 test 6, DEC Q333 a: Einstellungen is Cmd+, on macOS as usual there, Strg+E on Windows and Linux. */
    @Test
    fun settingsUseTheUsualKeyOfEachSystem() {
        val keys = listOf("Mac OS X", "Windows 11", "Linux").map { system ->
            os = system
            FxThread.run { (views.load("main").lookup(".menu-bar") as MenuBar).leaves().single { it.text == "Einstellungen..." }.accelerator.name }
        }

        assertEquals(listOf("Shortcut+Comma", "Shortcut+E", "Shortcut+E"), keys)
    }

    /** KB2 test 7, DEC Q339 a: the German menu writes "Strg" and "Esc" on Windows and Linux. */
    @Test
    fun theMenuWritesTheShortcutsInGerman() {
        val texts = FxThread.run {
            (views.load("main").lookup(".menu-bar") as MenuBar).leaves().filter { it.text in setOf("Einstellungen...", "Herunterfahren abbrechen", "Warteschlange anzeigen") }
                .map { it.accelerator.displayText }
        }

        assertEquals(listOf("Strg+E", "Esc", "F6"), texts)
    }

    /** KB2 test 8, P3: the shortcut of a disabled entry does nothing (Strg+T without a channel). */
    @Test
    fun theShortcutOfADisabledEntryDoesNothing() {
        accounts.overview = accounts.overview.copy(accounts = emptyList())

        FxThread.run {
            val root = views.load("main")
            javafx.scene.Scene(root)
            root.applyCss()
            ink.stroh.stfuok.keys.Keys.press(root, javafx.scene.input.KeyCode.T, shortcut = true)
        }

        assertEquals(emptyList(), actions)
    }

    /**
     * KB2 test 9, DEC Q262 a: F10 opens the first menu, on every system (the CI runs this on Linux, Windows and macOS).
     * BUG3a test 8 (DEC Q382 b): with the focus on its first entry, so that a screen reader is led into the menu.
     */
    @Test
    fun f10OpensTheFileMenuWithTheFocusOnItsFirstEntry() {
        val root = FxThread.run { views.load("main") }
        val stage = FxThread.run { javafx.stage.Stage().apply { scene = javafx.scene.Scene(root); show() } }
        val shown = try {
            FxThread.run { ink.stroh.stfuok.keys.Keys.press(root, javafx.scene.input.KeyCode.F10) }
            // The focus on the first entry comes one pulse later (FirstMenu); this run comes after it.
            FxThread.run {
                val open = (root.lookup(".menu-bar") as MenuBar).menus.filter { it.isShowing }.map { it.text }
                val focused = javafx.stage.Window.getWindows().filterIsInstance<javafx.scene.control.ContextMenu>()
                    .last { it.isShowing }.scene.focusOwner?.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT)
                open to focused
            }
        } finally {
            FxThread.run {
                (root.lookup(".menu-bar") as MenuBar).menus.forEach { it.hide() }
                stage.hide()
            }
        }

        assertEquals(listOf("Datei") to "Einstellungen...", shown)
    }

    /**
     * BUG5 test 7 (BUG5a P2, DEC Q388 a): the main window's list did not shrink at all. In a short window (960 x 485, a
     * maximized window on a 1920 x 1080 screen at 200 %) the queue is shorter than in a tall one, keeps room for 2
     * entries, and the window's content does not scroll vertically.
     */
    @Test
    fun inAShortWindowTheQueueShrinksAndTheWindowDoesNotScroll() {
        fun shown(height: Double): List<Double> {
            val root = views.load("main") as javafx.scene.layout.Region
            val scroll = ink.stroh.stfuok.keys.Reflow.wrap(root)
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(scroll, 960.0, height); show() }
            try {
                scroll.applyCss()
                scroll.layout()
                val list = root.lookup("#list") as javafx.scene.control.ListView<*>
                return listOf(list.height, root.height, scroll.viewportBounds.height)
            } finally {
                stage.close()
            }
        }
        val (short, tall, entry) = FxThread.run {
            val item = ink.stroh.stfuok.adapter.ui.queue.UploadItem(messages.bundle)
            javafx.scene.Scene(javafx.scene.layout.StackPane(item))
            item.applyCss()
            Triple(shown(485.0), shown(900.0), item.prefHeight(-1.0))
        }

        assertTrue(short[0] < tall[0], "the queue is ${short[0]} high in the short window and ${tall[0]} in the tall one")
        assertTrue(short[0] >= 2 * entry, "the queue (${short[0]}) has no room for 2 entries of $entry")
        assertTrue(short[1] <= short[2] + 0.5, "the content (${short[1]}) is higher than the window (${short[2]}): it scrolls")
    }

    private fun shutdownWaits() {
        runs.status = ink.stroh.stfuok.core.domain.RunStatus(
            ink.stroh.stfuok.core.domain.RunState.STOPPED, ink.stroh.stfuok.core.domain.EndAction.SHUT_DOWN, java.time.Instant.parse("2026-03-01T17:05:30Z"),
        )
        runEvents.publish(ink.stroh.stfuok.core.port.inbound.Event(ink.stroh.stfuok.core.port.inbound.EventType.END_ACTION_PENDING, "run", null, 1, java.time.Instant.EPOCH, emptyMap()))
    }

    /** KB2 test 16, P3: "Herunterfahren abbrechen" and its Esc work only while the shutdown waits. */
    @Test
    fun escCancelsOnlyAWaitingShutdown() {
        val enabled = FxThread.run {
            val root = views.load("main")
            javafx.scene.Scene(root)
            root.applyCss()
            val entry = (root.lookup(".menu-bar") as MenuBar).leaves().single { it.text == "Herunterfahren abbrechen" }
            val before = !entry.isDisable
            ink.stroh.stfuok.keys.Keys.press(root, javafx.scene.input.KeyCode.ESCAPE)
            shutdownWaits()
            val waiting = !entry.isDisable
            ink.stroh.stfuok.keys.Keys.press(root, javafx.scene.input.KeyCode.ESCAPE)
            before to waiting
        }

        assertEquals(false to true, enabled)
        assertEquals(listOf("cancelEndAction"), runs.calls)
    }

    /** KB2 test 17, DEC Q261 a: Esc in a text field (the speed limit) first leaves the field; the next Esc cancels the shutdown. */
    @Test
    fun escFirstLeavesATextField() {
        val steps = FxThread.run {
            val root = views.load("main")
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(root); show() }
            try {
                shutdownWaits()
                // An editable Spinner keeps the focus itself and hands the keys to its text field.
                val field = root.lookup("#number") as javafx.scene.control.Spinner<*>
                field.requestFocus()
                val focused = stage.scene.focusOwner === field
                ink.stroh.stfuok.keys.Keys.press(field, javafx.scene.input.KeyCode.ESCAPE)
                val left = stage.scene.focusOwner !== field
                val callsAfterFirst = runs.calls.toList()
                ink.stroh.stfuok.keys.Keys.press(stage.scene.focusOwner ?: root, javafx.scene.input.KeyCode.ESCAPE)
                listOf(focused, left, callsAfterFirst)
            } finally {
                stage.hide()
            }
        }

        assertEquals(listOf(true, true, emptyList<String>()), steps)
        assertEquals(listOf("cancelEndAction"), runs.calls)
    }

    /** KB2 test 18, P9: F6, F7 and F8 (and their entries) show the three tabs. */
    @Test
    fun f6ToF8ShowTheTabs() {
        val shown = FxThread.run {
            val root = views.load("main")
            javafx.scene.Scene(root)
            root.applyCss()
            val tabs = root.lookup(".tab-pane") as javafx.scene.control.TabPane
            listOf(javafx.scene.input.KeyCode.F8, javafx.scene.input.KeyCode.F7, javafx.scene.input.KeyCode.F6).map { key ->
                ink.stroh.stfuok.keys.Keys.press(root, key)
                tabs.selectionModel.selectedItem.text
            }
        }

        assertEquals(listOf("Videos, die nicht hochgeladen werden sollen", "Zu überwachende Pfade", "Warteschlange"), shown)
    }

    /** KB2 test 19, P9, DEC Q337 a: Strg+PageDown / Strg+PageUp show the next / previous tab, also from the queue list and the archive table. */
    @Test
    fun ctrlPageDownAndUpSwitchTabsFromTheLists() {
        val shown = FxThread.run {
            val root = views.load("main")
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(root); show() }
            try {
                val tabs = root.lookup(".tab-pane") as javafx.scene.control.TabPane
                val queue = tabs.tabs[0].content.lookup(".list-view")
                queue.requestFocus()
                val fromQueue = stage.scene.focusOwner === queue
                ink.stroh.stfuok.keys.Keys.press(queue, javafx.scene.input.KeyCode.PAGE_DOWN, shortcut = true)
                val next = tabs.selectionModel.selectedItem.text
                tabs.selectionModel.select(2)
                val archive = root.lookup(".table-view")
                archive.requestFocus()
                val fromArchive = stage.scene.focusOwner === archive
                ink.stroh.stfuok.keys.Keys.press(archive, javafx.scene.input.KeyCode.PAGE_UP, shortcut = true)
                listOf(fromQueue, next, fromArchive, tabs.selectionModel.selectedItem.text)
            } finally {
                stage.hide()
            }
        }

        assertEquals(listOf(true, "Zu überwachende Pfade", true, "Zu überwachende Pfade"), shown)
    }

    /** KB3 test 42, DEC Q340 a, Q344 a: "Hilfe / Support > Tastenkürzel" and F1 open the overview. */
    @Test
    fun f1OpensTheShortcutOverview() {
        FxThread.run {
            val root = views.load("main")
            javafx.scene.Scene(root)
            root.applyCss()
            ink.stroh.stfuok.keys.Keys.press(root, javafx.scene.input.KeyCode.F1)
        }

        assertEquals(listOf("shortcuts"), actions)
    }

    /** KB2 test 5: in the main window each shortcut fires its entry once, while the entry is enabled (JavaFX's accelerators). */
    @Test
    fun eachShortcutFiresItsEntryOnce() {
        val (fired, enabled) = FxThread.run {
            val root = views.load("main")
            javafx.scene.Scene(root)
            root.applyCss()
            val items = (root.lookup(".menu-bar") as MenuBar).leaves().filter { it.accelerator != null }
            val fired = mutableListOf<String>()
            items.forEach { item -> item.addEventHandler(javafx.event.ActionEvent.ACTION) { fired += item.text } }
            val enabled = items.filterNot { it.isDisable }.map { it.text }
            items.filterNot { it.isDisable }.forEach { item ->
                val key = javafx.scene.input.KeyCombination.valueOf(item.accelerator.name) as javafx.scene.input.KeyCodeCombination
                ink.stroh.stfuok.keys.Keys.press(root, key.code, shortcut = key.shortcut == javafx.scene.input.KeyCombination.ModifierValue.DOWN)
            }
            fired to enabled
        }

        assertEquals(enabled, fired)
        assertEquals(true, enabled.size >= 12, "most entries are enabled: $enabled")
    }

    /** DEC Q148: "Youtube:" with the channel as a link that opens the channel, and the mail login. */
    @Test
    fun theStatusBarShowsTheChannelAsALinkAndTheMailLogin() {
        accounts.overview = accounts.overview.copy(mailLogin = "me@example.org")
        val texts = FxThread.run {
            val bar = views.load("main").lookup(".status-bar") as Parent
            val link = bar.lookup(".hyperlink") as Hyperlink
            link.fire()
            bar.childrenUnmodifiable.map { (it as Labeled).text }
        }

        assertEquals(listOf("Youtube:", "Strohi", "Mailversand: me@example.org"), texts)
        assertEquals(listOf("browse https://www.youtube.com/channel/UC1"), actions)
    }

    /** DEC Q161, Q163, Q171, Q193, KB2 P3: the channel's entries and the queue's add and clear need a connected channel; "Kanal öffnen" a channel link. */
    @Test
    fun theChannelEntriesNeedAConnectedChannel() {
        accounts.overview = accounts.overview.copy(accounts = emptyList())

        val disabled = FxThread.run {
            val bar = views.load("main").lookup(".menu-bar") as MenuBar
            val names = listOf("Templates...", "Template-Papierkorb...", "Pfade...", "Playlists...", "Videos hinzufügen...", "Warteschlange leeren...", "Kanal öffnen")
            bar.menus.flatMap { it.items }.filter { it.text in names }.associate { it.text to it.isDisable }
        }

        assertEquals(
            mapOf(
                "Kanal öffnen" to true, "Playlists..." to true, "Templates..." to true, "Template-Papierkorb..." to true, "Pfade..." to true,
                "Videos hinzufügen..." to true, "Warteschlange leeren..." to true,
            ),
            disabled,
        )
    }

    /** PS7b P7: "Playlistservice..." needs no channel; without a connection the window says it is not set up. */
    @Test
    fun thePlaylistServiceEntryNeedsNoChannel() {
        accounts.overview = accounts.overview.copy(accounts = emptyList())

        val disabled = FxThread.run {
            val bar = views.load("main").lookup(".menu-bar") as MenuBar
            bar.menus.flatMap { it.items }.single { it.text == "Playlistservice..." }.isDisable
        }

        assertEquals(false, disabled)
    }

    /**
     * DEC W3: the main view starts the release notes and the update check once. BUG6 test 3 (DEC "Answers to the BUG6
     * questions"): with the main window, once it shows, so that they are modal over it; not again when it shows again.
     */
    @Test
    fun theStartStepsRunOnceWithTheMainWindowWhenItShows() {
        val (loaded, shown, stage) = FxThread.run {
            val root = views.load("main")
            val loaded = starts.toList()
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(root); show() }
            stage.hide()
            stage.show()
            Triple(loaded, starts.toList(), stage).also { stage.hide() }
        }

        assertEquals(emptyList(), loaded)
        assertEquals(listOf<javafx.stage.Window?>(stage), shown)
    }

    /** U48, DEC Q226: "Beenden" while uploads run asks the old question; "Nein" keeps the app. */
    @Test
    fun quittingWhileUploadingAsksFirst() {
        runs.status = ink.stroh.stfuok.core.domain.RunStatus(ink.stroh.stfuok.core.domain.RunState.QUEUE_ONLY)

        FxThread.run { views.loadWithController<MainController>("main").second.quit() }

        assertEquals(
            listOf(
                "confirm Schließen bestätigen | Aktuell werden Videos hochgeladen! Das Hochladen wird abgebrochen und kann beim " +
                    "nächsten Start des Programms fortgesetzt werden.\n\nMöchtest du das Programm wirklich schließen?",
            ),
            actions,
        )
    }

    /** U47, DEC Q227: a folder that cannot be opened is reported in German. */
    @Test
    fun aLogsFolderThatCannotBeOpenedIsReported() {
        logsFail = true

        FxThread.run { views.loadWithController<MainController>("main").second.openLogs() }
        FxThread.run { }

        assertEquals(listOf("logs", "info Logverzeichnis"), actions)
    }

    /** DEC X5, Q247: a main view that leaves its scene (a language switch builds a new one) stops following the account events. */
    @Test
    fun aReplacedViewStopsFollowingTheAccount() {
        val subscribed = FxThread.run {
            val scene = javafx.scene.Scene(views.load("main"))
            val before = accountEvents.subscribers.size
            scene.root = javafx.scene.layout.Pane()
            before
        }

        assertEquals(1 to 0, subscribed to accountEvents.subscribers.size)
    }
}
