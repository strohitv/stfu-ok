package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.ProcessInfo
import ink.stroh.stfuok.core.port.outbound.ProcessWatch
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.core.port.outbound.Subscription
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The programs a run can wait for, on the JDK's ProcessHandle (ADD 8, DEC Q14, H7): the processes of [user] whose
 * command the app can read, without the app itself; name is the command's file name, description its full path (the
 * JDK has no Windows file description). The end of a watched process is reported once through [executor] (the core
 * executor), never after cancel.
 */
class ProcessHandleWatcher(
    private val executor: (Runnable) -> Unit,
    private val user: String = System.getProperty("user.name"),
) : ProcessWatcherPort {

    override fun list(): List<ProcessInfo> {
        val self = ProcessHandle.current().pid()
        return ProcessHandle.allProcesses().use { handles ->
            handles.filter { it.pid() != self }.toList().mapNotNull(::describe)
        }
    }

    private fun describe(handle: ProcessHandle): ProcessInfo? {
        val info = handle.info()
        val owner = info.user().orElse(null) ?: return null
        if (!sameUser(owner)) return null
        val command = info.command().orElse(null) ?: return null
        val name = Path.of(command).fileName?.toString() ?: command
        return ProcessInfo(handle.pid(), name, command)
    }

    /** Windows reports "DOMAIN\user" and ignores case; elsewhere the name matches exactly. */
    private fun sameUser(owner: String) =
        if ('\\' in owner) owner.substringAfterLast('\\').equals(user, ignoreCase = true) else owner == user

    override fun watch(pid: Long, listener: () -> Unit): ProcessWatch {
        val handle = ProcessHandle.of(pid).orElse(null)
        if (handle == null || !handle.isAlive) return ProcessWatch.AlreadyEnded
        val done = AtomicBoolean(false)
        handle.onExit().thenRun { executor(Runnable { if (done.compareAndSet(false, true)) listener() }) }
        return ProcessWatch.Watching(Subscription { done.set(true) })
    }
}
