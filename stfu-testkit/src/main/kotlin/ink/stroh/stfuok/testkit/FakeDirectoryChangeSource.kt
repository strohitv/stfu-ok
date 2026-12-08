package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration

/** A change source whose events and signals the test sends by hand. */
class FakeDirectoryChangeSource : DirectoryChangeSource {
    private val listeners = mutableMapOf<String, DirectoryListener>()

    override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration {
        listeners[directory] = listener
        return WatchRegistration.Active { }
    }

    /** Sends [change] to the listener of [directory], if it is watched. */
    fun send(directory: String, change: FileChange) {
        listeners[directory]?.changed(change)
    }
}
