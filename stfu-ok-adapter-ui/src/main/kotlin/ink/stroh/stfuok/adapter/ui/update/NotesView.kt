package ink.stroh.stfuok.adapter.ui.update

import javafx.scene.layout.StackPane
import org.fxmisc.flowless.VirtualizedScrollPane

/**
 * The release notes (DEC Q397): their Markdown in a [NotesArea] with its own scroll bar; a followed link goes to
 * [openLink] (the system browser). JavaFX thread only.
 */
class NotesView(openLink: (String) -> Unit) : StackPane() {
    val area = NotesArea(openLink)

    init {
        children.setAll(VirtualizedScrollPane(area))
    }

    fun show(markdown: String) = area.show(markdown)
}
