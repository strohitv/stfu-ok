package ink.stroh.stfuok.adapter.ui.fx

import ink.stroh.stfuok.adapter.ui.components.DateTimeField
import ink.stroh.stfuok.adapter.ui.components.NotificationSettingsEditor
import ink.stroh.stfuok.adapter.ui.components.PlaylistTargetEditor
import ink.stroh.stfuok.adapter.ui.components.VideoDetailsEditor
import ink.stroh.stfuok.adapter.ui.starttimes.StartTimeSettings
import ink.stroh.stfuok.adapter.ui.templates.ScriptArea
import ink.stroh.stfuok.adapter.ui.templates.TemplatesController
import ink.stroh.stfuok.adapter.ui.archive.ArchiveController
import ink.stroh.stfuok.adapter.ui.archive.fakeArchiveController
import ink.stroh.stfuok.adapter.ui.paths.PathsDialogController
import ink.stroh.stfuok.adapter.ui.paths.WatchPathItem
import ink.stroh.stfuok.adapter.ui.paths.PathsController
import ink.stroh.stfuok.adapter.ui.paths.fakePathsController
import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.account.AccountModel
import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort
import ink.stroh.stfuok.adapter.ui.queue.QueueController
import ink.stroh.stfuok.adapter.ui.speedlimit.FakeBandwidthLimitPort
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitModel
import ink.stroh.stfuok.adapter.ui.queue.QueueListModel
import ink.stroh.stfuok.adapter.ui.queue.UploadItem
import ink.stroh.stfuok.adapter.ui.queue.UploadItemPresenter
import ink.stroh.stfuok.testkit.MutableClock
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.ComboBox
import javafx.scene.control.Labeled
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuButton
import javafx.scene.control.MenuItem
import javafx.scene.control.TitledPane
import javafx.scene.control.TabPane
import javafx.scene.control.TextInputControl
import java.nio.file.Path
import java.util.Collections
import java.util.Enumeration
import java.util.Locale
import java.util.ResourceBundle
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every FXML view loads with a test locale (spec/12): a pseudo-locale bundle marks each text as [[text]], so a text
 * that does not come from the bundle shows up unmarked. Views whose controllers need dependencies get fakes here.
 */
class ViewsInPseudoLocaleTest {
    private val base = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME).bundle
    private val pseudo = object : ResourceBundle() {
        override fun handleGetObject(key: String): Any = "[[${base.getString(key)}]]"
        override fun getKeys(): Enumeration<String> = Collections.enumeration(base.keySet())
    }
    private val pseudoMessages = UiMessages(pseudo, Locale.forLanguageTag("en-XA"))
    private val now = java.util.concurrent.Executor { it.run() }

    /** Controllers with dependencies get fakes; the others are made with their no-argument constructor. */
    private val views = FxmlViews(pseudoMessages) { type ->
        when (type) {
            QueueController::class.java -> QueueController(
                QueueListModel(FakeQueuePort(), FakeEventPort(), UploadItemPresenter(pseudoMessages, MutableClock()), pseudoMessages, now, now),
                pseudoMessages,
            )
            SpeedLimitController::class.java -> SpeedLimitController(SpeedLimitModel(FakeBandwidthLimitPort(), pseudoMessages, now, now)) {}
            PathsController::class.java -> fakePathsController(pseudoMessages, now)
            ArchiveController::class.java -> fakeArchiveController(pseudoMessages, now)
            ink.stroh.stfuok.adapter.ui.run.RunControlController::class.java -> ink.stroh.stfuok.adapter.ui.run.fakeRunControlController(pseudoMessages, now)
            PathsDialogController::class.java -> PathsDialogController()
            TemplatesController::class.java -> TemplatesController()
            MainController::class.java -> MainController(AccountModel(FakeAccountPort(), FakeEventPort(), pseudoMessages, now, now), { _, _ -> }, { _, _ -> }, {}, {})
            else -> type.getDeclaredConstructor().newInstance()
        }
    }
    private val names = Path.of("src/main/resources/ui").listDirectoryEntries("*.fxml").map { it.nameWithoutExtension }.sorted()

    /** A script editor shows the user's script and its line numbers, no UI texts (DEC Q172). */
    private fun texts(node: Node): List<String> = if (node is ScriptArea) emptyList() else listOfNotNull(
        (node as? Labeled)?.text,
        (node as? TextInputControl)?.promptText,
    ).plus((node as? MenuButton)?.items?.map { it.text } ?: emptyList())
        .plus(comboTexts(node))
        .plus((node as? TabPane)?.tabs?.flatMap { tab -> listOf(tab.text) + (tab.content?.let(::texts) ?: emptyList()) } ?: emptyList())
        .plus((node as? MenuBar)?.menus?.flatMap(::menuTexts) ?: emptyList())
        .plus((node as? TitledPane)?.content?.let(::texts) ?: emptyList())
        // BUG5b: the settings' sections, whose pages are inside a ScrollPane that has no children yet.
        .plus((node as? ink.stroh.stfuok.keys.SettingsPages)?.pages?.flatMap { listOf(it.text) + texts(it) } ?: emptyList())
        .filter { it.isNotEmpty() } + ((node as? Parent)?.childrenUnmodifiable?.flatMap { texts(it) } ?: emptyList())

    /** The items of a combo box as it shows them. */
    @Suppress("UNCHECKED_CAST")
    private fun comboTexts(node: Node): List<String> =
        (node as? ComboBox<Any?>)?.let { combo -> combo.items.map { combo.converter.toString(it) } } ?: emptyList()

    /** A separator has no text. */
    private fun menuTexts(item: MenuItem): List<String> = listOfNotNull(item.text) + ((item as? Menu)?.items?.flatMap(::menuTexts) ?: emptyList())

    @Test
    fun everyViewLoadsWithOnlyBundleTexts() {
        val unmarked = FxThread.run { names.associateWith { name -> texts(views.load(name)).filterNot { it.startsWith("[[") } } }

        assertEquals(listOf("add-videos", "archive", "edit-video", "main", "paths", "paths-dialog", "playlists", "playlistservice-not-set-up", "processes", "queue", "release-notes", "run-control", "select-template", "settings", "shortcuts", "sign-in", "speed-limit", "start-times", "template-bin", "templates", "update"), names)
        assertTrue(unmarked.values.all { it.isEmpty() }, "texts not from the bundle: $unmarked")
    }

    /**
     * DEC Q256: every window and dialog keeps 10 px to its edges (the old layout, docs/analysis/11); the main window's
     * menu bar spans the whole width and its tabs keep the distance instead.
     */
    @Test
    fun everyViewKeepsItsDistanceToTheEdges() {
        // Parts of the main window's tabs get their distance from the tab's border instead (checked with the templates window).
        val parts = setOf("queue", "paths", "archive", "run-control", "speed-limit")
        val paddings = FxThread.run {
            (names - parts).associateWith { name ->
                val root = views.load(name)
                javafx.scene.Scene(root)
                root.applyCss()
                val distance = if (name == "main") root.lookup(".tab-pane") as javafx.scene.layout.Region else root as javafx.scene.layout.Region
                distance.padding
            }
        }

        assertEquals(emptyMap(), paddings.filterValues { it != javafx.geometry.Insets(10.0) })
    }

    /** DEC Q258: the symbol buttons beside a list ("+", "↑", "↓", ...) have one width in every window that has them. */
    @Test
    fun symbolButtonColumnsHaveOneWidth() {
        val columns = FxThread.run {
            names.associateWith { name ->
                val root = views.load(name)
                javafx.scene.Scene(root, 1100.0, 760.0)
                root.applyCss()
                root.layout()
                root.lookupAll(".tool-column").map { column -> (column as Parent).childrenUnmodifiable.map { (it as javafx.scene.layout.Region).width }.toSet().size }
            }.filterValues { it.isNotEmpty() }
        }

        assertEquals(mapOf("paths-dialog" to listOf(1), "templates" to listOf(1)), columns)
    }

    /** All grids below [node], also inside tabs and titled panes. */
    private fun grids(node: Node): List<javafx.scene.layout.GridPane> =
        listOfNotNull(node as? javafx.scene.layout.GridPane) +
            ((node as? TabPane)?.tabs?.mapNotNull { it.content }?.flatMap(::grids) ?: emptyList()) +
            ((node as? TitledPane)?.content?.let(::grids) ?: emptyList()) +
            ((node as? ink.stroh.stfuok.keys.SettingsPages)?.pages?.flatMap(::grids) ?: emptyList()) +
            ((node as? Parent)?.childrenUnmodifiable?.flatMap(::grids) ?: emptyList())

    /** DEC Q256: every form grid has 10 px between its rows and columns. */
    @Test
    fun everyGridHasTheGaps() {
        val gaps = FxThread.run {
            names.flatMap { name ->
                val root = views.load(name)
                javafx.scene.Scene(root)
                root.applyCss()
                grids(root).map { "$name ${it.hgap} ${it.vgap}" }
            }
        }

        assertTrue(gaps.isNotEmpty())
        assertEquals(emptyList(), gaps.filterNot { it.endsWith(" 10.0 10.0") })
    }

    /** The fx:root components under ui/components, made the way FXML makes them (no arguments, the app's bundle). */
    @Test
    fun everyComponentLoadsWithOnlyBundleTexts() {
        val components = Path.of("src/main/resources/ui/components").listDirectoryEntries("*.fxml").map { it.nameWithoutExtension }.sorted()
        val before = UiBundle.current
        UiBundle.current = pseudo
        try {
            val unmarked = FxThread.run { (texts(DateTimeField()) + texts(NotificationSettingsEditor()) + texts(PlaylistTargetEditor()) + texts(StartTimeSettings()) + texts(UploadItem()) + texts(VideoDetailsEditor()) + texts(WatchPathItem())).filterNot { it.startsWith("[[") } }

            assertEquals(listOf("date-time-field", "notification-settings-editor", "playlist-target-editor", "start-time-settings", "upload-item", "video-details-editor", "watch-path-item"), components)
            assertEquals(emptyList(), unmarked)
        } finally {
            UiBundle.current = before
        }
    }
}
