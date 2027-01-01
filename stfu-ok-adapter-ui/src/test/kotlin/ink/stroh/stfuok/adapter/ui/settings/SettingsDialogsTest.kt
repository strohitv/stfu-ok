package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import javafx.scene.control.Button
import javafx.stage.Modality
import javafx.stage.Stage
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The settings dialog as a window (DEC Q151, P6, P7): opened with the stored values, closed by saving or the user. */
class SettingsDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val port = FakeSettingsPort()
    private val reported = mutableListOf<String>()
    private val stages = mutableListOf<Stage>()
    private val connection = FakePlaylistServiceConnectionPort()
    private var changed = 0
    private val dialogs = SettingsDialogs(
        FxmlViews(messages) { SettingsController() },
        messages,
        { SettingsModel(port, ink.stroh.stfuok.adapter.ui.update.FakeUpdatePort(), connection, messages, now, now) },
        showError = { reported += "error $it" },
        askTrust = { question -> reported += "ask ${question.lines().first()}"; true },
        stages = { Stage().also { stages += it } },
        connectionChanged = { changed++ },
        trayChanged = { trays += it },
        appearanceChanged = { appearances += it },
    )
    private val trays = mutableListOf<Boolean>()
    private val appearances = mutableListOf<ink.stroh.stfuok.core.domain.Appearance>()

    private fun save(stage: Stage) = stage.scene.root.lookupAll(".button").map { it as Button }.first { it.text == "Speichern" }.fire()

    @Test
    fun theDialogOpensModalWithItsTitleAndClosesAfterSaving() {
        val opened = FxThread.run {
            dialogs.open(null)
            stages.single().let { listOf(it.title, it.isShowing, it.modality) }
        }
        val showing = FxThread.run {
            save(stages.single())
            stages.single().isShowing
        }

        assertEquals(listOf("Einstellungen", true, Modality.WINDOW_MODAL), opened)
        assertEquals(false, showing)
        assertEquals(1, changed)
        assertEquals(listOf("settings", "saveSettings"), port.calls)
    }

    /** DEC P7: a refused save shows the error and the dialog stays open. */
    @Test
    fun aRefusedSaveShowsTheErrorAndStaysOpen() {
        port.saveRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))

        val showing = FxThread.run {
            dialogs.open(null)
            save(stages.single())
            stages.single().isShowing
        }

        assertEquals(true, showing)
        assertEquals(listOf("error " + messages.text(port.saveRefusal!!.message)), reported)
    }

    /** DEC P7: a failed read shows the error and no window. */
    @Test
    fun aFailedReadShowsTheErrorAndNoWindow() {
        port.readRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("READ"))

        val showing = FxThread.run {
            dialogs.open(null)
            stages.map { it.isShowing }
        }

        assertEquals(listOf(false), showing)
        assertEquals(listOf("error " + messages.text(port.readRefusal!!.message)), reported)
    }

    /** DEC X5, Q247: saving another language switches the texts and closes the dialog, with no hint. */
    @Test
    fun savingAnotherLanguageSwitchesAndCloses() {
        val showing = FxThread.run {
            dialogs.open(null)
            @Suppress("UNCHECKED_CAST")
            (stages.single().scene.root.lookup("#language") as javafx.scene.control.ComboBox<String>).value = "en"
            save(stages.single())
            stages.single().isShowing
        }

        assertEquals(false, showing)
        assertEquals("File", messages.text("menu.file"))
        assertEquals(emptyList(), reported)
    }

    /** PS7b P5: the dialog asks the trust question with its own seam. */
    @Test
    fun anUnknownCertificateIsAskedAboutByTheDialog() {
        connection.connector.next = ink.stroh.stfuok.core.domain.ConnectionTestResult.UnknownCertificate("AB:CD", "CN=playlists")

        FxThread.run {
            dialogs.open(null)
            val controller = stages.single().scene.root
            controller.lookup("#playlistServiceOn").let { (it as javafx.scene.control.CheckBox).isSelected = true }
            (controller.lookup("#playlistServiceKey") as javafx.scene.control.TextField).text = "key"
            (controller.lookup("#testConnectionButton") as Button).fire()
        }

        assertEquals("ask Der Playlistservice zeigt ein unbekanntes Zertifikat.", reported.first())
    }

    /**
     * KB3 tests 11 and 16: Strg+O "...", Strg+T "Verbindung testen", Enter and Strg+S "Speichern", Esc "Abbrechen";
     * "Vergessen" has none. BUG5b: a button's key works on the page that holds it, as on a tab (DEC Q337 a).
     */
    @Test
    fun theKeysOfTheDialog() {
        val fired = FxThread.run {
            dialogs.open(null)
            val scene = stages.single().scene
            val pages = scene.lookup(".settings-pages") as ink.stroh.stfuok.keys.SettingsPages
            // "Verbindung testen" is enabled only with the playlist service switched on.
            (scene.lookup("#playlistServiceOn") as javafx.scene.control.CheckBox).isSelected = true
            ink.stroh.stfuok.keys.KeyProbe.run {
                pages.showPageOf(scene.lookup("#chooseScriptButton"))
                fired(scene, shortcut(javafx.scene.input.KeyCode.O)) +
                    pages.showPageOf(scene.lookup("#testConnectionButton")).let { fired(scene, shortcut(javafx.scene.input.KeyCode.T)) } +
                    // As when the dialog opens: the list of the sections has the focus (P5).
                    pages.sections.requestFocus().let { fired(scene, key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.S), key(javafx.scene.input.KeyCode.ESCAPE)) }
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("chooseScriptButton", "testConnectionButton", "Speichern", "Speichern", "Abbrechen"), fired)
    }

    /** KB4 test 13, P7: a save tells the app the tray setting, so the icon goes or comes at once. */
    @Test
    fun aSaveTellsTheTraySetting() {
        FxThread.run {
            dialogs.open(null)
            (stages.single().scene.lookup("#noVisibleTray") as javafx.scene.control.CheckBox).isSelected = true
            save(stages.single())
        }

        assertEquals(listOf(true), trays)
    }

    /** AC4b P1: a save tells the chosen appearance, so the app switches its palette at once. */
    @Test
    fun aSaveTellsTheAppearance() {
        FxThread.run {
            dialogs.open(null)
            @Suppress("UNCHECKED_CAST")
            (stages.single().scene.lookup("#appearance") as javafx.scene.control.ComboBox<ink.stroh.stfuok.core.domain.Appearance>).value = ink.stroh.stfuok.core.domain.Appearance.DARK
            save(stages.single())
        }

        assertEquals(listOf(ink.stroh.stfuok.core.domain.Appearance.DARK), appearances)
    }
}
