package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.run.RecordingRunControl
import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import ink.stroh.stfuok.keys.AccessibilityAudit
import ink.stroh.stfuok.keys.Palettes
import javafx.scene.Parent
import javafx.scene.paint.Color
import javafx.scene.text.Text
import javafx.stage.Stage
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC7 test 25 (P6): both windows with notes that use every element of P5, in the light, dark and own high contrast
 * palettes: the audit finds nothing, every text of the notes is at least 4.5:1 on the area (WCAG 1.4.3), and the area
 * has the palette's colours (painted like a text field).
 */
class NotesAccessibilityTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val notes = ReleaseNotes(
        """
        # Eins
        ## Zwei
        ### Drei
        Text mit **fett**, *schräg*, `code` und [Link](https://example.org).

        - Punkt
          - tiefer
        1. Nummer

        ```
        val a = 1
        ```

        > Zitat

        ---

        | A | B |
        """.trimIndent(),
        "https://example.org/notes-de.md",
    )
    private val stages = mutableListOf<Stage>()

    private fun releaseNotesWindow(): Parent {
        val updates = FakeUpdatePort().apply { this.notes = this@NotesAccessibilityTest.notes }
        ReleaseNotesDialogs(
            FxmlViews(messages) { ReleaseNotesController() }, messages, { ReleaseNotesModel(updates, messages, now, now) },
            browser = {}, stages = { Stage().also { stages += it } },
        ).onDemand(null)
        return stages.last().scene.root
    }

    private fun updateWindow(): Parent {
        val updates = FakeUpdatePort().apply { offer = UpdateOffer("1.3.0", mapOf("de" to this@NotesAccessibilityTest.notes), installable = true) }
        UpdateDialogs(
            FxmlViews(messages) { UpdateController() }, messages,
            UpdateModel(updates, RecordingRunControl(), FakeEventPort(), messages, now, now),
            browser = {}, exit = {}, askTiming = { null }, stages = { Stage().also { stages += it } },
        ).start(null)
        return stages.last().scene.root
    }

    /** The audit's findings, every notes text under 4.5:1 on the area's background, and a background unlike a field's. */
    private fun gaps(window: String, root: Parent, palette: String): List<String> {
        root.scene.stylesheets += palette
        root.applyCss()
        root.layout()
        val area = AccessibilityAudit.nodes(root).filterIsInstance<NotesArea>().single()
        // The nearest plain colour behind the area, as the audit takes it; Modena's window where none paints one.
        val background = generateSequence(area as javafx.scene.Node?) { it.parent }.filterIsInstance<javafx.scene.layout.Region>()
            .firstNotNullOfOrNull { (it.background?.fills?.lastOrNull()?.fill as? Color)?.takeIf { color -> color.opacity > 0.0 } }
            ?: Color.web("#f4f4f4")
        val weak = AccessibilityAudit.nodes(area).filterIsInstance<Text>().filter { it.text.isNotBlank() }.mapNotNull { text ->
            val ratio = AccessibilityAudit.contrast(text.fill as Color, background)
            if (ratio < 4.5) "\"${text.text.trim()}\" %.1f:1".format(ratio) else null
        }
        // P6: the palette's colours: the area is painted like a text field of the same palette.
        val fieldFill = javafx.scene.control.TextField().also { javafx.scene.Scene(it).stylesheets += palette; it.applyCss() }.background.fills.last().fill
        // Modena paints a field's inside as a short shade into -fx-control-inner-background, its last stop.
        val field = (fieldFill as? javafx.scene.paint.LinearGradient)?.stops?.last()?.color ?: fieldFill
        val unlike = if (background != field) listOf("background $background, a field's $field") else emptyList()
        val name = palette.substringAfterLast('/')
        return AccessibilityAudit.audit(root).map { "$name $window: ${it.kind} ${it.node} ${it.detail}" } + (weak + unlike).map { "$name $window: $it" }
    }

    @Test
    fun bothWindowsPassTheAuditAndTheNotesHaveTheirContrastInEveryPalette() {
        val gaps = FxThread.run {
            listOf(Palettes.LIGHT, Palettes.DARK, Palettes.OWN_HIGH_CONTRAST).flatMap { palette ->
                gaps("release notes", releaseNotesWindow(), palette) + gaps("update", updateWindow(), palette)
            }.also { stages.forEach(Stage::hide) }
        }

        assertEquals(emptyList(), gaps)
    }
}
