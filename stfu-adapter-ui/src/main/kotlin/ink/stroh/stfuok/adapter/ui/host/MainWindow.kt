package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages

/**
 * The main window (DEC Q134): title from the bundle, the main view as content. Closing it hides it and calls [onClose];
 * the app goes on (DEC X2) until "Beenden".
 */
class MainWindow(
    private val messages: UiMessages,
    private val views: FxmlViews,
    private val frame: HostFrame,
    private val onClose: () -> Unit,
) {
    fun open() {
        frame.show(messages.text("main.title"), { views.load("main") }) {
            frame.hide()
            onClose()
        }
    }

    /** A new start or the Dock asks for the window (DEC Q229, X2). */
    fun bringBack() = frame.bringBack()

    /** When the app closes (the Spring context ends). */
    fun close() {
        frame.dispose()
    }
}
