package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import javafx.scene.control.Button
import javafx.scene.control.Labeled
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executor
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import javafx.application.Platform
import javafx.scene.Parent
import java.net.URI
import java.net.URLDecoder
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS7a items 33, 34, 3: the component on JavaFX's headless platform. */
class PlaylistServiceWindowTest {
    private val fake = FakePlaylistServiceClient(version = "1.2.3")
    private val direct = Executor { it.run() }
    private val ticker = ManualTicker()

    private fun context(locale: Locale = Locale.GERMAN, fx: Executor = direct, waiter: Executor = direct, openSettings: (() -> Unit)? = null) = WindowContext(
        client = fake,
        address = "pi.local",
        locale = locale,
        worker = direct,
        fx = fx,
        waiter = waiter,
        zone = ZoneId.of("Europe/Berlin"),
        browser = { true },
        ticker = ticker,
        onAccessKeyRenewed = {},
        openSettings = openSettings,
    )

    @Test
    fun theComponentShowsTheStatusLineAndTheThreeTabsWithTextsFromTheBundle() {
        val shown = FxThread.run {
            val window = PlaylistServiceWindow(context())
            window.open()
            val buttons = window.lookupAll(".button").filterIsInstance<Button>()
            listOf(
                window.tabs.tabs.map { it.text },
                window.statusAddress.text,
                window.statusVersion.text,
                window.statusState.text,
                buttons.none { it.text.isNullOrBlank() || it.text.startsWith("%") },
            )
        }

        assertEquals(listOf(listOf("Kanäle", "Aufgaben", "Einstellungen"), "pi.local", "Version 1.2.3", "Verbunden", true), shown)
    }

    /** Polls [read] on the JavaFX thread until it gives a value (no sleeping; at most 10 s). */
    private fun <T : Any> eventually(read: () -> T?): T {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (System.nanoTime() < deadline) {
            FxThread.run(read)?.let { return it }
        }
        error("nothing in time")
    }

    @Test
    fun aSmokeTestLinksAChannelCreatesATaskRetriesAndDeletesItAndTheTableFollows() {
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//r"))
        val waiter = Executors.newSingleThreadExecutor()
        val dialogs = CopyOnWriteArrayList<Parent>()
        val told = CopyOnWriteArrayList<String>()
        try {
            val window = FxThread.run {
                PlaylistServiceWindow(context(fx = Executor { Platform.runLater(it) }, waiter = waiter)).apply {
                    ask = { true }
                    tell = { told += it }
                    showDialog = { _, content -> dialogs += content; {} }
                    open()
                }
            }
            eventually { window.statusState.text.takeIf { it == "Verbunden" } }

            FxThread.run { window.link() }
            val signIn = eventually { dialogs.filterIsInstance<SignInPane>().firstOrNull() }
            val state = URI(signIn.address.text).rawQuery.split("&").first { it.startsWith("state=") }.substringAfter("=").let { URLDecoder.decode(it, Charsets.UTF_8) }
            FxThread.run {
                signIn.pasted.text = "http://127.0.0.1:1/?state=$state&code=code-1"
                signIn.accept()
            }
            eventually { window.channels.items.singleOrNull()?.text }

            FxThread.run { window.newTask() }
            val dialog = eventually { dialogs.filterIsInstance<TaskDialogPane>().firstOrNull() }
            FxThread.run {
                dialog.channel.value = dialog.channel.items.first()
                dialog.video.text = "dQw4w9WgXcQ"
                dialog.playlist.editor.text = "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf"
                dialog.immediately.isSelected = false
                dialog.date.value = LocalDate.of(2099, 1, 1)
                dialog.save()
            }
            val created = eventually { window.tasks.items.singleOrNull() }
            assertEquals(listOf("dQw4w9WgXcQ", "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", "01.01.2099 00:00", "Offen", "0", ""), created.cells())

            FxThread.run {
                window.tasks.selectionModel.select(0)
                window.retryTask()
            }
            eventually { window.tasks.items.singleOrNull()?.takeIf { it.task.version == created.task.version + 1 } }

            FxThread.run {
                window.tasks.selectionModel.select(0)
                window.deleteTask()
            }
            eventually { window.tasks.items.takeIf { it.isEmpty() } }
            assertEquals(emptyList(), told)
        } finally {
            waiter.shutdownNow()
        }
    }

    @Test
    fun aLanguageSwitchShowsEveryTextInTheNewLanguageAndKeepsTabAndFilters() {
        val shown = FxThread.run {
            val window = PlaylistServiceWindow(context())
            window.open()
            window.tabs.selectionModel.select(1)
            window.textFilter.text = "Folge"
            window.stateFilter.value = window.stateFilter.items.first { it.value == "FAILED" }

            window.switchLanguage(Locale.ENGLISH)

            listOf(
                window.tabs.tabs.map { it.text },
                window.tabs.selectionModel.selectedIndex,
                window.textFilter.text,
                window.stateFilter.value.label,
                window.statusState.text,
                window.newTask.text,
            )
        }

        assertEquals(listOf(listOf("Channels", "Tasks", "Settings"), 1, "Folge", "Failed", "Connected", "New ..."), shown)
    }

    /** KB3 test 37: the window's keys; a tab's keys only while it is shown, a list's keys (Del, F2, Strg+G of a task) while it has the focus. */
    @Test
    fun theKeysOfTheWindow() {
        val fired = FxThread.run {
            val window = PlaylistServiceWindow(context(openSettings = {}))
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(window); show() }
            try {
                window.open()
                // The commands that need a channel or a task: enabled here, the keys are what this test checks.
                window.unlink.disableProperty().unbind()
                listOf(window.unlink, window.editTask, window.deleteTask, window.retryTask, window.deleteAllTasks).forEach { it.isDisable = false }
                ink.stroh.stfuok.keys.KeyProbe.run {
                    val scene = stage.scene
                    val status = fired(scene, shortcut(javafx.scene.input.KeyCode.G), shortcut(javafx.scene.input.KeyCode.E))
                    val channels = fired(scene, shortcut(javafx.scene.input.KeyCode.N, on = "channels"), key(javafx.scene.input.KeyCode.DELETE))
                    fired(scene, shortcut(javafx.scene.input.KeyCode.PAGE_DOWN))
                    val tasks = fired(
                        scene, shortcut(javafx.scene.input.KeyCode.R, on = "tasks"), key(javafx.scene.input.KeyCode.F5), shortcut(javafx.scene.input.KeyCode.N),
                        key(javafx.scene.input.KeyCode.F2), key(javafx.scene.input.KeyCode.DELETE), shortcut(javafx.scene.input.KeyCode.G), shortcut(javafx.scene.input.KeyCode.L),
                    )
                    fired(scene, shortcut(javafx.scene.input.KeyCode.PAGE_DOWN))
                    val settings = fired(scene, shortcut(javafx.scene.input.KeyCode.S))
                    status + channels + tasks + settings
                }
            } finally {
                stage.hide()
            }
        }

        assertEquals(
            listOf(
                "reconnect", "openSettings", "link", "unlink", "refresh", "refresh", "newTask", "editTask", "deleteTask", "retryTask", "deleteAllTasks", "saveSettings",
            ),
            fired,
        )
    }

    /** KB3 test 38, DEC Q341 a: the window's questions (unlink, delete, delete all, new key) answer "Nein" on Enter and Esc. */
    @Test
    fun theQuestionsAnswerNoOnEnterAndEsc() {
        val buttons = FxThread.run {
            val question = PlaylistServiceWindow(context()).question("Verknüpfung wirklich lösen?")
            listOf(question.yes, question.no).map { type ->
                val button = question.alert.dialogPane.lookupButton(type) as Button
                "${button.text} default=${button.isDefaultButton} esc=${button.isCancelButton}"
            } + question.alert.title
        }

        assertEquals(listOf("Ja default=false esc=false", "Nein default=true esc=true", "Frage"), buttons)
    }

    /** The stage of the dialog whose content is a [T], as the window's default showDialog opens it. */
    private inline fun <reified T> dialogStage(): javafx.stage.Stage =
        javafx.stage.Window.getWindows().filterIsInstance<javafx.stage.Stage>().last { it.isShowing && it.scene?.root is T }

    /** KB3 test 39: the task dialog (Enter and Strg+S "Speichern", Esc "Abbrechen") and the sign-in (Strg+O, Enter and Strg+S "Übernehmen", Esc). */
    @Test
    fun theKeysOfTheTaskDialogAndTheSignIn() {
        val fired = FxThread.run {
            val window = PlaylistServiceWindow(context())
            window.open()
            ink.stroh.stfuok.keys.KeyProbe.run {
                window.newTask()
                val task = dialogStage<TaskDialogPane>()
                (task.scene.root as TaskDialogPane).save.isDisable = false
                val inTask = fired(task.scene, key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.S), key(javafx.scene.input.KeyCode.ESCAPE))
                task.hide()
                val session = SignInSession("https://accounts.example.org/o", false, ink.stroh.stfuok.oauth.LoopbackReceiver("state"), "verifier")
                window.showDialog("Anmelden", SignInPane(session, WindowTexts(Locale.GERMAN), { true }))
                val signIn = dialogStage<SignInPane>()
                val inSignIn = fired(
                    signIn.scene, shortcut(javafx.scene.input.KeyCode.O), key(javafx.scene.input.KeyCode.ENTER, on = "pasted"), shortcut(javafx.scene.input.KeyCode.S),
                    key(javafx.scene.input.KeyCode.ESCAPE), key(javafx.scene.input.KeyCode.ESCAPE),
                )
                signIn.hide()
                inTask + inSignIn
            }
        }

        // In the sign-in the first Esc leaves the pasted field (DEC Q261 a).
        assertEquals(listOf("save", "save", "cancel", "openBrowser", "accept", "accept", "-", "cancel"), fired)
    }

    /** KB3 test 41, Q343 a: the menu bar; an entry presses its button with its tab shown first; tab keys are not shown in the menu. */
    @Test
    fun theMenuBarHasTheWindowsCommands() {
        val (menus, pressed) = FxThread.run {
            val window = PlaylistServiceWindow(context(openSettings = {}))
            window.open()
            val bar = window.lookup(".menu-bar") as javafx.scene.control.MenuBar
            val menus = bar.menus.map { menu -> menu.text to menu.items.map { it.text + (it.accelerator?.let { key -> " [${key.name}]" } ?: "") } }
            val pressed = mutableListOf<String>()
            // Without a scene the tabs' content is not among the children yet: every button, so that none runs its own action.
            fun all(node: javafx.scene.Node): List<javafx.scene.Node> = listOf(node) + ((node as? javafx.scene.Parent)?.childrenUnmodifiable?.flatMap(::all) ?: emptyList()) +
                ((node as? javafx.scene.control.TabPane)?.tabs?.mapNotNull { it.content }?.flatMap(::all) ?: emptyList())
            all(window).filterIsInstance<Button>().distinct().forEach { button ->
                button.addEventFilter(javafx.event.ActionEvent.ACTION) { event -> pressed += "${button.id}@${window.tabs.selectionModel.selectedItem.text}"; event.consume() }
            }
            listOf(window.unlink, window.editTask, window.deleteTask, window.retryTask, window.deleteAllTasks).forEach { it.disableProperty().unbind(); it.isDisable = false }
            bar.menus.flatMap { it.items }.forEach { it.fire() }
            menus to pressed.toList()
        }

        assertEquals(
            listOf(
                "Verbindung" to listOf("Erneut verbinden [Shortcut+G]", "Einstellungen öffnen [Shortcut+E]"),
                "Kanäle" to listOf("Kanal verknüpfen ...", "Verknüpfung lösen"),
                "Aufgaben" to listOf("Aktualisieren [Shortcut+R]", "Neu ...", "Bearbeiten ...", "Löschen", "Erneut versuchen", "Alle löschen"),
            ),
            menus,
        )
        assertEquals(
            listOf("reconnect@Kanäle", "openSettings@Kanäle", "link@Kanäle", "unlink@Kanäle") +
                listOf("refresh", "newTask", "editTask", "deleteTask", "retryTask", "deleteAllTasks").map { "$it@Aufgaben" },
            pressed,
        )
    }
}
