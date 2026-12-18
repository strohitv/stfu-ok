package ink.stroh.stfuok.adapter.ui.host

import java.nio.file.Files
import java.nio.file.Path

/**
 * The first time the main window is closed, [show] tells that the app goes on (DEC Q231, Z1); the [marker] file
 * remembers it across restarts.
 */
class BackgroundHint(private val marker: Path, private val show: () -> Unit) {
    fun windowHidden() {
        if (Files.exists(marker)) return
        runCatching {
            Files.createDirectories(marker.parent)
            Files.createFile(marker)
        }
        show()
    }
}
