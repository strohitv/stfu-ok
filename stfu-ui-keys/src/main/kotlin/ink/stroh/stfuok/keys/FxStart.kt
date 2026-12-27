package ink.stroh.stfuok.keys

import javafx.application.Platform

/**
 * Runs window work on the JavaFX thread for a program whose windows are JavaFX Stages (AC2c P1, P5): starts JavaFX
 * with the work when it does not run yet ([startup] throws when it does; then [later]). Implicit exit is turned off
 * first, so hiding the only window (the program runs on in the background) never ends JavaFX.
 */
class FxStart(
    private val startup: (Runnable) -> Unit = Platform::startup,
    private val later: (Runnable) -> Unit = Platform::runLater,
    private val implicitExit: (Boolean) -> Unit = Platform::setImplicitExit,
) {
    fun run(work: () -> Unit) {
        implicitExit(false)
        try {
            startup(Runnable(work))
        } catch (_: IllegalStateException) {
            later(Runnable(work))
        }
    }
}
