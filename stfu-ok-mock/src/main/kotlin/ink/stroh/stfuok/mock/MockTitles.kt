package ink.stroh.stfuok.mock

import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.stage.Stage
import javafx.stage.Window

/**
 * CS7a1 P10 (DEC Q391): every window's title of the mock ends with " (Mock)", also a title set later (a language
 * switch), so the two JARs are never mixed up. Nothing in stfu-ok-app knows of it. JavaFX thread only.
 */
object MockTitles {
    const val SUFFIX = " (Mock)"

    fun install(windows: ObservableList<Window> = Window.getWindows()) {
        fun follow(window: Window) {
            if (window !is Stage) return
            mark(window)
            window.titleProperty().addListener { _, _, _ -> mark(window) }
        }
        windows.forEach(::follow)
        windows.addListener(ListChangeListener { change -> while (change.next()) change.addedSubList.forEach(::follow) })
    }

    private fun mark(stage: Stage) {
        val title = stage.title ?: return
        if (!title.endsWith(SUFFIX)) stage.title = title + SUFFIX
    }
}
