package ink.stroh.stfuok.adapter.ui.a11y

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
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.keys.AccessibilityAudit
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import java.nio.file.Files

/**
 * AC2: the accessibility audit over every view of stfu-ok, in German, laid out at 1024 x 720; the findings go to
 * target/accessibility-audit.md, which AC2 copies into docs/analysis/16b-accessibility-audit.md. AC3 and AC4 turn
 * the findings into fixes and then into assertions; this test only checks that every view was audited.
 */
class AccessibilityReportTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = java.util.concurrent.Executor { it.run() }

    /** Controllers with dependencies get fakes, as in ViewsInPseudoLocaleTest. */
    private val views = FxmlViews(messages) { type ->
        when (type) {
            QueueController::class.java -> QueueController(
                QueueListModel(FakeQueuePort(), FakeEventPort(), UploadItemPresenter(messages, MutableClock()), messages, now, now),
                messages,
            )
            SpeedLimitController::class.java -> SpeedLimitController(SpeedLimitModel(FakeBandwidthLimitPort(), messages, now, now)) {}
            PathsController::class.java -> fakePathsController(messages, now)
            ArchiveController::class.java -> fakeArchiveController(messages, now)
            ink.stroh.stfuok.adapter.ui.run.RunControlController::class.java -> ink.stroh.stfuok.adapter.ui.run.fakeRunControlController(messages, now)
            PathsDialogController::class.java -> PathsDialogController()
            TemplatesController::class.java -> TemplatesController()
            MainController::class.java -> MainController(AccountModel(FakeAccountPort(), FakeEventPort(), messages, now, now), { _, _ -> }, { _, _ -> }, {}, {})
            else -> type.getDeclaredConstructor().newInstance()
        }
    }
    private val names = Path.of("src/main/resources/ui").listDirectoryEntries("*.fxml").map { it.nameWithoutExtension }.sorted()

    /** Every view in [palette] (AC4: the app's palettes are on every scene), laid out at [width] x [height]. */
    private fun audited(
        palette: String = ink.stroh.stfuok.keys.Palettes.LIGHT, width: Double = 1024.0, height: Double = 720.0, font: String? = null,
    ) = FxThread.run {
        names.associateWith { name ->
            // AC4 P4: as in the app, the window's content scrolls (Reflow) instead of being cut.
            val root = ink.stroh.stfuok.keys.Reflow.wrap(views.load(name))
            font?.let { root.style = "-fx-font-family: \"$it\";" }
            javafx.scene.Scene(root, width, height).stylesheets += palette
            root.applyCss()
            root.layout()
            AccessibilityAudit.audit(root)
        }
    }

    /** AC3 test 2: every control has a spoken name, every field a label, every tooltip is also the control's help. */
    @Test
    fun noViewHasAControlWithoutANameALabelOrItsHelp() {
        val missing = audited().flatMap { (view, list) ->
            list.filter { it.kind in AC3_KINDS }.map { "$view: ${it.kind} ${it.node} ${it.detail}" }
        }

        assertEquals(emptyList(), missing)
    }

    /** AC4 test 4, 11, AC4b test 6, 7: in light, dark and the own high contrast: text 4.5:1, borders and focus 3:1, buttons 24 x 24. */
    @Test
    fun noViewHasWeakContrastOrASmallButton() {
        val weak = listOf(ink.stroh.stfuok.keys.Palettes.LIGHT, ink.stroh.stfuok.keys.Palettes.DARK, ink.stroh.stfuok.keys.Palettes.OWN_HIGH_CONTRAST).flatMap { palette ->
            audited(palette).flatMap { (view, list) ->
                list.filter { it.kind in AC4_KINDS }.map { "${palette.substringAfterLast('/')} $view: ${it.kind} ${it.node} ${it.detail}" }
            }
        }

        assertEquals(emptyList(), weak)
    }

    /**
     * AC4 test 8, P4 (WCAG 1.4.4, 1.4.10, Q351 a): at 200 % on a 1280 x 1024 screen (640 x 512) no text is cut, in the
     * system's font and in a wide one (DejaVu Sans, a common Linux default; where it is missing JavaFX takes its own).
     */
    @Test
    fun atTwoHundredPercentNoTextIsCut() {
        val cut = listOf(null, "DejaVu Sans").flatMap { font ->
            audited(width = 640.0, height = 512.0, font = font).flatMap { (view, list) ->
                list.filter { it.kind == AccessibilityAudit.Kind.CUT_TEXT }.map { "${font ?: "system font"}, $view: ${it.node} ${it.detail}" }
            }
        }

        assertEquals(emptyList(), cut)
    }

    /**
     * BUG5 test 19 (BUG5b P6): every page of the settings, each while it is shown (only the shown page's texts can be
     * cut), in each palette, at 1024 x 720 and at 200 % (640 x 512): no finding of any kind.
     */
    @Test
    fun everySettingsPageIsAuditedWhileItIsShown() {
        val findings = FxThread.run {
            listOf(ink.stroh.stfuok.keys.Palettes.LIGHT, ink.stroh.stfuok.keys.Palettes.DARK, ink.stroh.stfuok.keys.Palettes.OWN_HIGH_CONTRAST).flatMap { palette ->
                listOf(1024.0 to 720.0, 640.0 to 512.0).flatMap { (width, height) ->
                    val pages = views.load("settings") as ink.stroh.stfuok.keys.SettingsPages
                    val root = ink.stroh.stfuok.keys.Reflow.wrap(pages)
                    javafx.scene.Scene(root, width, height).stylesheets += palette
                    pages.pages.filter { it.isVisible }.flatMap { page ->
                        pages.sections.selectionModel.select(page)
                        root.applyCss()
                        root.layout()
                        AccessibilityAudit.audit(root).map { "${palette.substringAfterLast('/')} ${width}x$height ${page.text}: ${it.kind} ${it.node} ${it.detail}" }
                    }
                }
            }
        }

        assertEquals(emptyList(), findings)
    }

    @Test
    fun everyViewIsAuditedAndTheFindingsAreWritten() {
        val findings = audited()

        val report = buildString {
            appendLine("# Accessibility audit of the views (AC2, generated by AccessibilityReportTest)")
            appendLine()
            appendLine("Each view laid out at 1024 x 720 in German. NO_NAME: no spoken name (WCAG 1.1.1, 4.1.2); NO_LABEL: no")
            appendLine("label points to the field (1.3.1); NO_HELP: a tooltip that is not the control's help (AC3 P5); LOW_CONTRAST:")
            appendLine("text under 4.5:1 (1.4.3); SMALL_TARGET: a button narrower")
            appendLine("than 24 or lower than 22 pixels (2.5.8).")
            appendLine()
            appendLine("| View | Findings | Kind | Control | Detail |")
            appendLine("|---|---|---|---|---|")
            findings.forEach { (view, list) ->
                if (list.isEmpty()) appendLine("| $view | 0 | | | |")
                list.forEachIndexed { index, finding ->
                    appendLine("| ${if (index == 0) view else ""} | ${if (index == 0) list.size.toString() else ""} | ${finding.kind} | ${finding.node} | ${finding.detail} |")
                }
            }
            appendLine()
            appendLine("Total: ${findings.values.sumOf { it.size }} findings in ${findings.size} views; " +
                AccessibilityAudit.Kind.entries.joinToString { kind -> "${findings.values.sumOf { list -> list.count { it.kind == kind } }} $kind" } + ".")
        }
        Files.createDirectories(Path.of("target"))
        Files.writeString(Path.of("target/accessibility-audit.md"), report)

        assertEquals(names, findings.keys.toList())
    }

    private companion object {
        val AC3_KINDS = setOf(AccessibilityAudit.Kind.NO_NAME, AccessibilityAudit.Kind.NO_LABEL, AccessibilityAudit.Kind.NO_HELP)
        val AC4_KINDS = setOf(AccessibilityAudit.Kind.LOW_CONTRAST, AccessibilityAudit.Kind.LOW_UI_CONTRAST, AccessibilityAudit.Kind.SMALL_TARGET)
    }
}
