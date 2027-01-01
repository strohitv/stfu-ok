package ink.stroh.stfuok.adapter.ui

import java.awt.Desktop
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executor

/**
 * Opens a folder in the system's file manager (U47, DEC Q227) through java.awt.Desktop on [worker]; a missing folder is
 * created first; no desktop support or an error calls `failed`, the reason goes to the log.
 */
class SystemFolders(
    private val open: (Path) -> Unit = { Files.createDirectories(it); Desktop.getDesktop().open(it.toFile()) },
    private val worker: Executor = Executor { Thread.ofVirtual().name("stfu-ok-folders").start(it) },
    private val log: System.Logger = System.getLogger(SystemFolders::class.java.name),
) {
    fun open(folder: Path, failed: () -> Unit) = worker.execute {
        runCatching { open.invoke(folder) }.onFailure { error ->
            log.log(System.Logger.Level.WARNING, "The folder {0} could not be opened: {1}", folder, error.toString())
            failed()
        }
    }
}
