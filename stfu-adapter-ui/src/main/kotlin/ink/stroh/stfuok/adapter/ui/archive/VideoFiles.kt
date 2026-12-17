package ink.stroh.stfuok.adapter.ui.archive

import javafx.stage.FileChooser
import javafx.stage.Window

/** Chooses files to add to the archive: a UI-local seam, so tests need no native dialog. JavaFX thread only. */
fun interface VideoFiles {
    /** The chosen files, empty when the user cancelled; [allFiles] names the only filter (old "Alle Dateien|*.*"). */
    fun choose(owner: Window?, title: String, allFiles: String): List<String>
}

/** The JavaFX file chooser, several files at once. */
class FxVideoFiles : VideoFiles {
    override fun choose(owner: Window?, title: String, allFiles: String): List<String> = FileChooser().apply {
        this.title = title
        extensionFilters += FileChooser.ExtensionFilter(allFiles, "*.*")
    }.showOpenMultipleDialog(owner)?.map { it.absolutePath }.orEmpty()
}
