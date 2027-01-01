package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource

/** Proves the contract on a reference that compares snapshots when asked (DEC Q113: no polling adapter in the app). */
class SnapshotDirectoryChangeSourceIT : DirectoryChangeSourceContract() {
    private val reference = SnapshotDirectoryChangeSource()

    override fun createSource(): DirectoryChangeSource = reference

    override fun deliver() = reference.compare()
}
