package ink.stroh.stfuok.adapter.ui.settings

import javafx.stage.FileChooser
import javafx.stage.Window
import java.io.File

/** Chooses the end action script (DEC V2): a UI-local seam, so tests need no native dialog. JavaFX thread only. */
fun interface ScriptFiles {
    /** The chosen file, or null when the user cancelled; the folder of [initial] is shown first when it exists. */
    fun choose(owner: Window?, title: String, initial: String): String?
}

/** The JavaFX file chooser, all files. */
class FxScriptFiles : ScriptFiles {
    override fun choose(owner: Window?, title: String, initial: String): String? = FileChooser().apply {
        this.title = title
        File(initial).parentFile?.takeIf { it.isDirectory }?.let { initialDirectory = it }
    }.showOpenDialog(owner)?.absolutePath
}
