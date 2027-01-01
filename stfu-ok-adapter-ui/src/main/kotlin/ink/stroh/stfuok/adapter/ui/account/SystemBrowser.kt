package ink.stroh.stfuok.adapter.ui.account

import java.awt.Desktop
import java.net.URI
import java.util.concurrent.Executor

/**
 * The system browser through java.awt.Desktop (DEC O5), called on [worker] so neither the JavaFX nor the Swing thread
 * waits for it. No desktop support, a browser error or an invalid address calls `failed`; the reason goes to the log.
 */
class SystemBrowser(
    private val browse: (URI) -> Unit = { Desktop.getDesktop().browse(it) },
    private val worker: Executor = Executor { Thread.ofVirtual().name("stfu-ok-browser").start(it) },
    private val log: System.Logger = System.getLogger(SystemBrowser::class.java.name),
) : Browser {
    override fun open(address: String, failed: () -> Unit) = worker.execute {
        runCatching { browse(URI(address)) }.onFailure { error ->
            log.log(System.Logger.Level.WARNING, "The browser could not open {0}: {1}", address, error.toString())
            failed()
        }
    }
}
