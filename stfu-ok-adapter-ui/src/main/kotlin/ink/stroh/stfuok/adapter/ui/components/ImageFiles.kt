package ink.stroh.stfuok.adapter.ui.components

import javafx.stage.FileChooser
import javafx.stage.Window
import java.io.File

/** Chooses a thumbnail (DEC Q222): a UI-local seam, so tests need no native dialog. JavaFX thread only. */
fun interface ImageFiles {
    /**
     * The chosen file, or null when the user cancelled; [filters] names the image filter and the all-files filter, the
     * folder of [initial] is shown first when it exists.
     */
    fun choose(owner: Window?, title: String, filters: List<String>, initial: String): String?
}

/** The JavaFX file chooser: images (jpg, jpeg, png, gif, bmp) first, then all files. */
class FxImageFiles : ImageFiles {
    override fun choose(owner: Window?, title: String, filters: List<String>, initial: String): String? = FileChooser().apply {
        this.title = title
        extensionFilters += FileChooser.ExtensionFilter(filters[0], "*.jpg", "*.jpeg", "*.png", "*.gif", "*.bmp")
        extensionFilters += FileChooser.ExtensionFilter(filters[1], "*.*")
        File(initial).parentFile?.takeIf { it.isDirectory }?.let { initialDirectory = it }
    }.showOpenDialog(owner)?.absolutePath
}
