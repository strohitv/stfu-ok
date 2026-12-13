package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages

/** The main window (DEC Q134): title from the bundle, the main view as content; closing it closes the app. */
class MainWindow(
    private val messages: UiMessages,
    private val views: FxmlViews,
    private val frame: HostFrame,
    private val onClose: () -> Unit,
) {
    fun open() {
        frame.show(messages.text("main.title"), { views.load("main") }, onClose)
    }

    /** When the app closes (the Spring context ends). */
    fun close() {
        frame.dispose()
    }
}
