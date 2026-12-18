package ink.stroh.stfuok.adapter.ui.host

import javafx.scene.Parent

/** The Swing window that hosts JavaFX content (spec/04); a seam so the window's logic is tested without a display. */
interface HostFrame {
    /** Shows the window; [content] is called on the JavaFX Application Thread, [onCloseRequest] when the user closes it. */
    fun show(title: String, content: () -> Parent, onCloseRequest: () -> Unit)

    fun dispose()

    /** Hides the window; the app goes on (DEC X2). */
    fun hide()

    /** Shows the hidden or minimized window again in front (DEC X2, Q229). */
    fun bringBack()
}
