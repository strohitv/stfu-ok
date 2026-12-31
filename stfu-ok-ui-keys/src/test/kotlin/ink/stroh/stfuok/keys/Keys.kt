package ink.stroh.stfuok.keys

import javafx.event.Event
import javafx.event.EventTarget
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent

/** Test helper: presses keys the way the platform this test runs on sends them (Shortcut is Cmd on macOS). */
object Keys {
    private val mac = System.getProperty("os.name").startsWith("Mac")

    /** Presses [code] on [target]; [shortcut] adds the platform's shortcut key. */
    fun press(target: EventTarget, code: KeyCode, shortcut: Boolean = false, control: Boolean = false, meta: Boolean = false) {
        val event = KeyEvent(
            KeyEvent.KEY_PRESSED, "", "", code, false,
            control || (shortcut && !mac), false, meta || (shortcut && mac),
        )
        Event.fireEvent(target, event)
    }

    /** Releases [code] on [target], as after [press] (a focused button fires on the release). */
    fun release(target: EventTarget, code: KeyCode, shortcut: Boolean = false) {
        Event.fireEvent(target, KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, shortcut && !mac, false, shortcut && mac))
    }
}
