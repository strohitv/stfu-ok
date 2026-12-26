package ink.stroh.stfuok.adapter.ui.host

import javafx.scene.Parent
import javafx.scene.control.TabPane
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages

/**
 * The main window (DEC Q134): title from the bundle, the main view as content. Closing it only calls [onClose]: the app
 * decides whether it [hide]s or quits (KB4 P4, MainShell).
 */
class MainWindow(
    private val messages: UiMessages,
    private val views: FxmlViews,
    private val frame: HostFrame,
    private val onClose: () -> Unit,
) {
    /** The shown main view; JavaFX thread only. */
    private var root: Parent? = null

    fun open() {
        frame.show(messages.text("main.title"), ::build) { onClose() }
        messages.onSwitch { frame.replace(messages.text("main.title"), ::build) }
    }

    /** The main view in the current language; after a switch on the tab the old view had selected (DEC X5, Q247). */
    private fun build(): Parent {
        val selected = (root?.lookup(".tab-pane") as? TabPane)?.selectionModel?.selectedIndex
        return views.load("main").also { view ->
            selected?.let { (view.lookup(".tab-pane") as? TabPane)?.selectionModel?.select(it) }
            root = view
        }
    }

    /** The window goes, the app goes on in the background (KB4 P4). */
    fun hide() = frame.hide()

    /** A new start or the Dock asks for the window (DEC Q229, X2). */
    fun bringBack() = frame.bringBack()

    /** When the app closes (the Spring context ends). */
    fun close() {
        frame.dispose()
    }
}
