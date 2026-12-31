package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.testkit.ProcessWatcherContract

/** The contract on the JDK's ProcessHandle (DEC H7): Linux here, Windows and macOS in CI. */
class ProcessHandleWatcherIT : ProcessWatcherContract() {
    override fun createWatcher(executor: (Runnable) -> Unit): ProcessWatcherPort = ProcessHandleWatcher(executor)
}
