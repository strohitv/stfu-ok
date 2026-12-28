package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.keys.AccessibilityAudit
import ink.stroh.stfuok.oauth.LoopbackReceiver
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import javafx.scene.Parent
import javafx.scene.Scene
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC3 test 3: the playlist service window and its dialogs: every control has a name, every field a label, every tooltip is help. */
class WindowAccessibilityTest {
    private val fake = FakePlaylistServiceClient(version = "1.2.3")
    private val direct = Executor { it.run() }
    private val texts = WindowTexts(Locale.GERMAN)
    private val zone = ZoneId.of("Europe/Berlin")

    private fun context() = WindowContext(
        client = fake, address = "pi.local", locale = Locale.GERMAN, worker = direct, fx = direct, waiter = direct, zone = zone,
        browser = { true }, ticker = ManualTicker(), onAccessKeyRenewed = {}, openSettings = {},
    )

    /** On the JavaFX thread: the gaps a screen reader or a weak eye would meet in [root]. */
    private fun gaps(name: String, root: Parent): List<String> = listOf(ink.stroh.stfuok.keys.Palettes.LIGHT, ink.stroh.stfuok.keys.Palettes.DARK, ink.stroh.stfuok.keys.Palettes.OWN_HIGH_CONTRAST).flatMap { palette ->
        gaps(name, root, palette).map { "${palette.substringAfterLast('/')} $it" }
    }

    private fun gaps(name: String, root: Parent, palette: String): List<String> {
        // AC4 tests 4, 8: in the light palette also no weak contrast and no small button, and at 200 % on a
        // 1280 x 1024 screen (640 x 512, the content scrolling as in the app) no cut text.
        val window = (root.parent as? javafx.scene.control.ScrollPane) ?: ink.stroh.stfuok.keys.Reflow.wrap(root)
        (window.scene ?: Scene(window, 640.0, 512.0)).stylesheets.setAll(palette)
        window.applyCss()
        window.layout()
        return AccessibilityAudit.audit(window)
            .map { "$name: ${it.kind} ${it.node} ${it.detail}" }
    }

    @Test
    fun theWindowTheTaskDialogAndTheSignInHaveNoGaps() {
        val gaps = FxThread.run {
            val window = PlaylistServiceWindow(context()).also { it.open() }
            val connection = ConnectionModel(fake, "pi.local", texts, direct, direct)
            val task = TaskDialogPane(TaskDialogModel(fake, texts, direct, direct, connection, zone, emptyList(), null), texts)
            val session = SignInSession("https://accounts.example.org/o", false, LoopbackReceiver("state"), "verifier")
            gaps("window", window) + gaps("task dialog", task) + gaps("sign-in", SignInPane(session, texts, { true }))
        }

        assertEquals(emptyList(), gaps)
    }

    /** AC3 test 9, P7: the error under the task's playlist is the field's help while it shows. */
    @Test
    fun thePlaylistErrorIsThePlaylistFieldsHelp() {
        val help = FxThread.run {
            val connection = ConnectionModel(fake, "pi.local", texts, direct, direct)
            val model = TaskDialogModel(fake, texts, direct, direct, connection, zone, emptyList(), null)
            val pane = TaskDialogPane(model, texts)
            model.playlistError.set("Die Playlist gibt es nicht mehr.")
            val shown = pane.playlist.accessibleHelp
            model.playlistError.set("")
            listOf(shown, pane.playlist.accessibleHelp)
        }

        assertEquals(listOf<String?>("Die Playlist gibt es nicht mehr.", null), help)
    }
}
