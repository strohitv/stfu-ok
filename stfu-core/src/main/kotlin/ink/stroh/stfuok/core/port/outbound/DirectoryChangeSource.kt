package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.FileChange

/**
 * Outbound port: native change notifications for one directory (spec/07,
 * DEC Q31a). The adapter calls the listener on the core's executor (DEC Q31h).
 */
interface DirectoryChangeSource {
    fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration
}

interface DirectoryListener {
    fun changed(change: FileChange)

    /** Events were lost, for example a full event buffer. */
    fun overflow()

    /** The directory was deleted, renamed or unplugged; no more events come. */
    fun unavailable(reason: String)
}

sealed interface WatchRegistration {
    data class Active(val subscription: Subscription) : WatchRegistration

    /** Native watching is not possible here (unsupported file system, watch limit, ...); [reason] is for the log. */
    data class Failed(val reason: String) : WatchRegistration
}

fun interface Subscription {
    fun cancel()
}
