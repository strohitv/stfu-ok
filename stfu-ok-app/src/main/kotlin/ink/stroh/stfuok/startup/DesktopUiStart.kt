package ink.stroh.stfuok.startup

import java.util.concurrent.ThreadFactory

/**
 * Opens the main window when the app is ready, if the desktop UI is [enabled] (DEC Q134), and closes the app when
 * the user closes it. The exit runs on its own thread: it waits for the Spring context to close, which must not
 * block the Swing thread that reported the close request (adapters still use it while closing).
 */
class DesktopUiStart(
    private val enabled: Boolean,
    private val open: () -> Unit,
    private val exit: () -> Unit,
    private val threads: ThreadFactory,
) {
    fun ready() {
        if (enabled) open()
    }

    fun closeRequested() {
        threads.newThread(exit).start()
    }
}
