package ink.stroh.stfuok.adapter.ui.paths

import javafx.stage.DirectoryChooser
import javafx.stage.Window
import java.io.File

/** Chooses a directory (DEC T7): a UI-local seam, so tests need no native dialog. JavaFX thread only. */
fun interface Directories {
    /** The chosen directory, or null when the user cancelled; [initial] is shown first when it exists. */
    fun choose(owner: Window?, initial: String?): String?
}

/** The JavaFX directory chooser. */
class FxDirectories : Directories {
    override fun choose(owner: Window?, initial: String?): String? = DirectoryChooser().apply {
        initial?.let(::File)?.takeIf { it.isDirectory }?.let { initialDirectory = it }
    }.showDialog(owner)?.absolutePath
}
