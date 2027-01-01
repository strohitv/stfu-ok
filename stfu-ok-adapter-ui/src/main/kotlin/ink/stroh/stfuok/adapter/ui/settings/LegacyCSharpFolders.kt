package ink.stroh.stfuok.adapter.ui.settings

import javafx.stage.DirectoryChooser
import javafx.stage.Window
import java.io.File

/** Chooses the folder of the old STFU installation (CS6 P9): a UI-local seam, so tests need no native dialog. */
fun interface LegacyCSharpFolders {
    /** The chosen folder, or null when the user cancelled; [initial] is shown first when it exists. */
    fun choose(owner: Window?, title: String, initial: String): String?
}

/** The JavaFX folder chooser. */
class FxLegacyCSharpFolders : LegacyCSharpFolders {
    override fun choose(owner: Window?, title: String, initial: String): String? = DirectoryChooser().apply {
        this.title = title
        File(initial).takeIf { it.isDirectory }?.let { initialDirectory = it }
    }.showDialog(owner)?.absolutePath
}
