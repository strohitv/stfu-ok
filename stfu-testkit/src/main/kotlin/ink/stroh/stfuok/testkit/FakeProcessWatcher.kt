package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ProcessInfo
import ink.stroh.stfuok.core.port.outbound.ProcessWatch
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.core.port.outbound.Subscription

/** Programs that run until a test ends them. */
class FakeProcessWatcher : ProcessWatcherPort {
    /** The running programs, in no particular order. */
    val processes = mutableListOf<ProcessInfo>()
    private val listeners = mutableMapOf<Long, () -> Unit>()

    /** The ids watched right now. */
    val watched: Set<Long> get() = listeners.keys.toSet()

    fun start(pid: Long, name: String, description: String = name) {
        processes += ProcessInfo(pid, name, description)
    }

    /** Ends the program [pid] and tells whoever watches it. */
    fun end(pid: Long) {
        processes.removeAll { it.pid == pid }
        listeners.remove(pid)?.invoke()
    }

    override fun list(): List<ProcessInfo> = processes.toList()

    override fun watch(pid: Long, listener: () -> Unit): ProcessWatch {
        if (processes.none { it.pid == pid }) return ProcessWatch.AlreadyEnded
        listeners[pid] = listener
        return ProcessWatch.Watching(Subscription { listeners.remove(pid) })
    }
}
