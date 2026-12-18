package ink.stroh.stfuok.adapter.ui

import java.util.concurrent.atomic.AtomicBoolean

/** The start steps that need the UI (DEC W3): they run with the first main view only, not after a language switch (DEC X5). */
class StartSteps(private val steps: () -> Unit) {
    private val done = AtomicBoolean(false)

    fun run() {
        if (done.compareAndSet(false, true)) steps()
    }
}
