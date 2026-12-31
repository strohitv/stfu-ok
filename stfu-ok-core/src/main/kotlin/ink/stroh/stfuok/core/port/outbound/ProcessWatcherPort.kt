package ink.stroh.stfuok.core.port.outbound

/**
 * Outbound port: the programs a run can wait for (ADD 8, analysis/05 3.2), by process id as in the old app
 * (DEC Q14). Listeners run on the core thread.
 */
interface ProcessWatcherPort {
    /** The processes of this user that the app can see, without the app itself. */
    fun list(): List<ProcessInfo>

    /** Watches [pid]; [listener] runs once when it ends. */
    fun watch(pid: Long, listener: () -> Unit): ProcessWatch
}

/** A running program as the wait-for-programs dialog lists it. */
data class ProcessInfo(val pid: Long, val name: String, val description: String)

sealed interface ProcessWatch {
    data class Watching(val subscription: Subscription) : ProcessWatch

    /** The process had ended before it could be watched. */
    data object AlreadyEnded : ProcessWatch
}
