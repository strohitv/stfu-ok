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

    private fun pane() = ControlSettingsPane(
        texts,
        ControlSettingsModel(ControlSettingsFile(folder), key, OtherServiceModel(texts, ErrorTexts(WindowTexts(Locale.GERMAN)), direct, direct) { FakePlaylistServiceClient() }),
    ).apply { onClose = { closed += "close" } }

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
}
