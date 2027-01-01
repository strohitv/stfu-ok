package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.stage.Stage
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Neue Funktionen von STFU-OK" (old W12, DEC W3): the notes, "Beim nächsten Start anzeigen", "Schließen". */
class ReleaseNotesDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val updates = FakeUpdatePort().apply {
        notesAtStart = ReleaseNotes("# Neu", null)
        options = ink.stroh.stfuok.core.port.inbound.UpdaterOptions(showReleaseNotes = true, includePreReleases = false)
    }
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<ReleaseNotesController>()
    private val opened = mutableListOf<String>()
    private val dialogs = ReleaseNotesDialogs(
        FxmlViews(messages) { ReleaseNotesController().also { controllers += it } },
        messages,
        { ReleaseNotesModel(updates, messages, now, now) },
        browser = { opened += it },
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun theNotesShowAtStartAndTheCheckboxChangesTheOption() {
        val states = FxThread.run {
            dialogs.atStart(null)
            val stage = stages.single()
            val controller = controllers.single()
            val shown = listOf(stage.title, controller.heading.text, controller.showAtStart.text, "${controller.showAtStart.isSelected}")
            controller.showAtStart.isSelected = false
            controller.closeButton.fire()
            shown + "${stage.isShowing}"
        }

        assertEquals(listOf("Neue Funktionen von STFU-OK", "Neue Funktionen dieser Version:", "Beim nächsten Start anzeigen", "true", "false"), states)
        assertEquals("changeOptions false false", updates.calls.last())
    }

    /**
     * DEC Q397: the notes' Markdown in the notes area; DEC Q396 a: it is named by the heading's text. BUG6 test 10 (DEC
     * Q406 a): through the heading tied to it, as Windows names a text area by its label.
     */
    @Test
    fun theNotesShowInTheAreaNamedByTheHeading() {
        val shown = FxThread.run {
            dialogs.atStart(null)
            val area = (controllers.single().notesBox.children.single() as NotesView).area
            val label = area.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.LABELED_BY) as? javafx.scene.Node
            listOf(area.text, label?.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT)).also { stages.single().close() }
        }

        assertEquals(listOf("Neu", "Neue Funktionen dieser Version:"), shown)
    }

    /**
     * DEC Q396 a: Windows' UI Automation cannot read the notes (DEC Q397), so the window starts on "Schließen", a named
     * control, instead of on the notes (Enter on the check box would tick it). AC7 test 23: Shift+Tab from it reaches
     * "Im Browser öffnen", where a screen reader can read them.
     */
    @Test
    fun theNotesOpenOnCloseAndShiftTabReachesTheBrowserButton() {
        updates.notesAtStart = ReleaseNotes("# Neu", "https://example.org/notes-de.md")
        val focused = FxThread.run {
            dialogs.atStart(null)
            val scene = stages.single().scene
            val controller = controllers.single()
            val first = scene.focusOwner === controller.closeButton
            javafx.event.Event.fireEvent(
                controller.closeButton,
                javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", javafx.scene.input.KeyCode.TAB, true, false, false, false),
            )
            listOf(first, scene.focusOwner === controller.browserButton).also { stages.single().close() }
        }

        assertEquals(listOf(true, true), focused)
    }

    /** AC7 test 22 (P8): "Im Browser öffnen" opens the notes' page; without notes it is hidden. */
    @Test
    fun theBrowserButtonOpensTheNotesPageAndIsHiddenWithoutNotes() {
        updates.notes = ReleaseNotes("# Neu", "https://example.org/notes-de.md")
        val shown = FxThread.run {
            dialogs.onDemand(null)
            updates.notes = null
            dialogs.onDemand(null)
            val (with, without) = controllers.map { it.browserButton }
            with.fire()
            stages.forEach(Stage::hide)
            listOf(with.text, with.isVisible, with.isManaged, without.isVisible, without.isManaged)
        }

        assertEquals(listOf("Im Browser öffnen", true, true, false, false), shown)
        assertEquals(listOf("https://example.org/notes-de.md"), opened)
    }

    /** BUG6 test 1 (DEC "Answers to the BUG6 questions", Q404): the notes from the Help menu block the main window. */
    @Test
    fun theNotesOnDemandAreModalOverTheirOwner() {
        val (owner, shown) = FxThread.run {
            val owner = Stage().apply { show() }
            dialogs.onDemand(owner)
            val stage = stages.single()
            (owner to listOf(stage.owner, stage.modality)).also { stage.hide(); owner.hide() }
        }

        assertEquals(listOf(owner, javafx.stage.Modality.WINDOW_MODAL), shown)
    }

    /** DEC X5, Q247: a language switch closes the open notes; "Hilfe" opens them again in the new language. */
    @Test
    fun aLanguageSwitchClosesTheNotes() {
        val showing = FxThread.run {
            dialogs.onDemand(null)
            messages.switchTo(UiLanguage("en"))
            stages.single().isShowing
        }

        assertEquals(false, showing)
    }

    /** KB3 tests 14 and 16: Enter and Esc "Schließen" (as before), and its tooltip names both keys (DEC Q340 a). */
    @Test
    fun theKeysOfTheDialog() {
        val shown = FxThread.run {
            dialogs.onDemand(null)
            val stage = stages.single()
            val keys = ink.stroh.stfuok.keys.KeyProbe.run {
                fired(stage.scene, key(javafx.scene.input.KeyCode.ENTER), key(javafx.scene.input.KeyCode.ESCAPE))
            }
            stage.hide()
            keys + "${controllers.single().closeButton.tooltip?.text}"
        }

        // The dialog writes the keys for the system it runs on: German names, JavaFX's symbols on macOS (DEC Q339 a).
        val mac = System.getProperty("os.name").startsWith("Mac")
        fun javaFx(key: String) = javafx.scene.input.KeyCombination.valueOf(key).displayText
        assertEquals(listOf("closeButton", "closeButton", if (mac) "${javaFx("Enter")}, ${javaFx("Esc")}" else "Enter, Esc"), shown)
    }

    /** BUG5 test 8 (BUG5a P1, P3): at 200 % "Neue Funktionen" was taller than the screen, its title bar out of reach. */
    @Test
    fun theNotesOpenInsideTheUsableArea() {
        val area = javafx.geometry.Rectangle2D(0.0, 0.0, 640.0, 512.0)
        val windows = javafx.collections.FXCollections.observableArrayList<javafx.stage.Window>()
        val fitted = ReleaseNotesDialogs(
            FxmlViews(messages) { ReleaseNotesController() }, messages, { ReleaseNotesModel(updates, messages, now, now) },
            browser = {}, stages = { Stage().also { windows += it } },
        )
        val bounds = FxThread.run {
            ink.stroh.stfuok.keys.FitToScreen.install(windows) { area }
            fitted.onDemand(null)
            val stage = windows.last() as Stage
            listOf(stage.x, stage.y, stage.width, stage.height).also { stage.hide() }
        }

        kotlin.test.assertTrue(bounds[0] >= 0.0 && bounds[1] >= 0.0 && bounds[2] <= 640.0 && bounds[3] <= 512.0, "$bounds")
    }
}
