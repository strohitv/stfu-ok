package ink.stroh.stfuok.adapter.ui.playlistservice

import java.awt.Desktop
import java.net.URI

/**
 * PS7b P7: the browser of the playlist service window, through java.awt.Desktop like stfu-ok's SystemBrowser (DEC O5)
 * but answering at once whether it opened [open]'s address; the window then shows the address to copy (PS7a P4).
 */
class WindowBrowser(
    private val browse: (URI) -> Unit = { Desktop.getDesktop().browse(it) },
    private val log: System.Logger = System.getLogger(WindowBrowser::class.java.name),
) {
    fun open(address: String): Boolean = runCatching { browse(URI(address)) }
        .onFailure { log.log(System.Logger.Level.WARNING, "The browser could not open the sign-in address: {0}", it.toString()) }
        .isSuccess
}
