package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.WindowTexts
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The settings dialog's view (DEC Q314 c): the fields of the chosen kind of service work, the others do not. */
class ControlSettingsPaneTest {
    @TempDir
    lateinit var folder: Path

    private val direct = Executor { it.run() }
    private val texts = ControlTexts(Locale.GERMAN)
    private val key = OtherServiceKey {
        object : PasswordEntries {
            override fun get(service: String, account: String): String? = null
            override fun set(service: String, account: String, password: String) = Unit
            override fun delete(service: String, account: String) = Unit
        }
    }
    private val closed = mutableListOf<String>()

    private fun model() =
        ControlSettingsModel(ControlSettingsFile(folder), key, OtherServiceModel(texts, ErrorTexts(WindowTexts(Locale.GERMAN)), direct, direct) { FakePlaylistServiceClient() })

    private fun pane(model: ControlSettingsModel = model()) = ControlSettingsPane(texts, model).apply { onClose = { closed += "close" } }

    @Test
    fun theChosenKindOfServiceEnablesItsFieldsAndSavingCloses() {
        val states = FxThread.run {
            val pane = pane()
            fun disabled() = listOf(pane.serviceFolder, pane.serviceJar, pane.address, pane.accessKey, pane.test).map { it.isDisabled }
            val local = disabled()
            pane.other.isSelected = true
            val other = disabled()
            pane.address.text = "playlists.example.org"
            pane.save()
            listOf(local, other, listOf(pane.language.items.map { pane.language.converter.toString(it) }))
        }

        assertEquals(listOf(false, false, true, true, true), states[0])
        assertEquals(listOf(true, true, false, false, false), states[1])
        assertEquals(listOf(listOf("Wie das System", "Deutsch", "English")), states[2])
        assertEquals(ControlSettings(service = ServiceMode.OTHER, otherAddress = "playlists.example.org"), ControlSettingsFile(folder).load())
        assertEquals(listOf("close"), closed)
    }

    /** PS11 tests 1 and 7 (DEC Q374): the checkbox is in group "Playlistservice" under the local fields, bound and disabled for another service. */
    @Test
    fun theStartWithTheWindowIsUnderTheLocalFieldsAndOnlyForThisComputer() {
        val states = FxThread.run {
            val pane = pane()
            val box = pane.startWithWindow
            val group = pane.settingsPages.pages
                .first { generateSequence(box as javafx.scene.Node) { it.parent }.any { node -> node === it } }.text
            val local = box.isDisabled
            pane.other.isSelected = true
            val other = box.isDisabled
            pane.local.isSelected = true
            box.isSelected = true
            pane.save()
            listOf(group, box.text, local, other)
        }

        assertEquals(listOf<Any>("Playlistservice", "Beim Öffnen des Fensters starten, wenn er nicht läuft", false, true), states)
        assertEquals(true, ControlSettingsFile(folder).load().startWithWindow)
    }

    /** KB3 test 40: Strg+T "Verbindung testen" (with another service chosen), Enter and Strg+S "Speichern", Esc "Abbrechen"; "Vergessen" has no key. */
    @Test
    fun theKeysOfTheSettings() {
        val fired = FxThread.run {
            val pane = pane()
            pane.other.isSelected = true
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(pane); show() }
            try {
                ink.stroh.stfuok.keys.KeyProbe.run {
                    fired(
                        stage.scene, shortcut(javafx.scene.input.KeyCode.T), key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.S),
                        key(javafx.scene.input.KeyCode.ESCAPE),
                    )
                }
            } finally {
                stage.hide()
            }
        }

        assertEquals(listOf("test", "Speichern", "Speichern", "Abbrechen"), fired)
    }

    /** AC3 test 3: the settings. */
    @Test
    fun theSettingsHaveNoGapsForScreenReaders() {
        assertEquals(emptyList(), FxThread.run { accessibilityGaps(pane()) })
    }

    /** AC4b test 3, P1 (DEC X11): group "Oberfläche" holds "Sprache" and "Darstellung"; a saved choice is told at once. */
    @Test
    fun theAppearanceIsChosenInGroupOberflaecheAndToldWhenSaved() {
        val told = mutableListOf<ControlSettings>()
        val seen = FxThread.run {
            val model = model().apply { onSaved = { told += it } }
            val pane = pane(model)
            val group = pane.settingsPages.pages.single { it.text == "Oberfläche" }
            val choices = pane.appearance.items.map { pane.appearance.converter.toString(it) }
            pane.appearance.value = ink.stroh.stfuok.keys.Palettes.Choice.HIGH_CONTRAST
            pane.save()
            listOf(choices, listOf(pane.language, pane.appearance).all { it in group.lookupAll(".combo-box") })
        }

        assertEquals(listOf(listOf("Wie das System", "Hell", "Dunkel", "Hoher Kontrast"), true), seen)
        assertEquals(listOf(ink.stroh.stfuok.keys.Palettes.Choice.HIGH_CONTRAST), told.map { it.appearance })
        assertEquals(ink.stroh.stfuok.keys.Palettes.Choice.HIGH_CONTRAST, ControlSettingsFile(folder).load().appearance)
    }

    /** BUG5 test 18 (BUG5b, DEC Q377): the groups are sections with their pages, in the order of the groups before. */
    @Test
    fun theGroupsAreSectionsInTheirOrder() {
        val headings = FxThread.run { pane().settingsPages.sections.items.map { it.text } }

        assertEquals(listOf("Playlistservice", "Desktop", "Oberfläche"), headings)
    }

    /** BUG5 test 19 (BUG5b P6): every page of the settings, each while it is shown, has no gap in any palette. */
    @Test
    fun everyPageHasNoAccessibilityGapWhileItIsShown() {
        val gaps = FxThread.run {
            val pane = pane()
            pane.settingsPages.pages.flatMap { page ->
                pane.settingsPages.sections.selectionModel.select(page)
                accessibilityGaps(pane).map { "${page.text}: $it" }
            }
        }

        assertEquals(emptyList(), gaps)
    }
}
