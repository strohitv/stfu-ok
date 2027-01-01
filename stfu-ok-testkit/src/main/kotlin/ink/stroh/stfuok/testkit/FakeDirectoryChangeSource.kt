package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration

/** A change source whose events and signals the test sends by hand. */
class FakeDirectoryChangeSource : DirectoryChangeSource {
    private val listeners = mutableMapOf<String, DirectoryListener>()
    private val refused = mutableMapOf<String, String>()

    /** How often each directory was registered, refused or not. */
    val registrations = mutableMapOf<String, Int>()

    override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration {
        registrations.merge(directory, 1, Int::plus)
        refused[directory]?.let { return WatchRegistration.Failed(it) }
        listeners[directory] = listener
        return WatchRegistration.Active { listeners.remove(directory, listener) }
    }

    /** The directories with an active subscription. */
    val watched: Set<String> get() = listeners.keys.toSet()

    /** Makes registering [directory] fail with [reason], like an unsupported file system. */
    fun refuse(directory: String, reason: String) {
        refused[directory] = reason
    }

    /** Sends [change] to the listener of [directory], if it is watched. */
    fun send(directory: String, change: FileChange) {
        listeners[directory]?.changed(change)
    }

    /** Signals lost events for [directory]. */
    fun overflow(directory: String) {
        listeners[directory]?.overflow()
    }

    /** Signals that [directory] went away. */
    fun unavailable(directory: String) {
        listeners[directory]?.unavailable("gone (fake)")
    }
}
