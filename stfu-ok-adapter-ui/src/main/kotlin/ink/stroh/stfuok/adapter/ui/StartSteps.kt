package ink.stroh.stfuok.adapter.ui

import javafx.stage.Window
import java.util.concurrent.atomic.AtomicBoolean

/** The start steps that need the UI (DEC W3): they run with the first main view only, not after a language switch (DEC X5). */
class StartSteps(private val steps: (owner: Window?) -> Unit) {
    private val done = AtomicBoolean(false)

    /** [owner] is the main window; the steps' windows are modal over it (BUG6). */
    fun run(owner: Window?) {
        if (done.compareAndSet(false, true)) steps(owner)
    }
}
