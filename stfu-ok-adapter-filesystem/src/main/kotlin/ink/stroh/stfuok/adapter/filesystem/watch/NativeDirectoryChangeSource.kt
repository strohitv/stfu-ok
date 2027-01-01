package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import java.util.concurrent.Executor

/**
 * The selection component of spec/07 (DEC F4, Q113): the native mechanism of this OS, or none, so that every watch
 * gives Failed and the core polls. Errors of a mechanism become Failed with the reason, never an exception.
 */
class NativeDirectoryChangeSource internal constructor(
    /** For the log: the mechanism in use, for example "inotify". */
    val mechanism: String,
    private val delegate: DirectoryChangeSource,
) : DirectoryChangeSource, AutoCloseable {

    override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration = try {
        delegate.watch(directory, recursive, listener)
    } catch (e: Exception) {
        WatchRegistration.Failed("$mechanism cannot watch $directory: ${e.javaClass.simpleName}: ${e.message}")
    }

    override fun close() {
        (delegate as? AutoCloseable)?.close()
    }

    companion object {
        /** Signals reach the listeners only through [executor], the core's executor in the app (DEC Q31h, F6). */
        fun forOs(osName: String, executor: Executor): NativeDirectoryChangeSource {
            val os = osName.lowercase()
            return when {
                os.startsWith("linux") ->
                    NativeDirectoryChangeSource("inotify", WatchServiceDirectoryChangeSource(executor, false, "sun.nio.fs.LinuxWatchService"))
                os.startsWith("windows") ->
                    NativeDirectoryChangeSource("ReadDirectoryChangesW", WatchServiceDirectoryChangeSource(executor, true, "sun.nio.fs.WindowsWatchService"))
                os.startsWith("mac") -> NativeDirectoryChangeSource("FSEvents", FsEventsDirectoryChangeSource(executor))
                else -> NativeDirectoryChangeSource("none", None("no native directory monitoring on $osName"))
            }
        }
    }

    private class None(private val reason: String) : DirectoryChangeSource {
        override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener) = WatchRegistration.Failed(reason)
    }
}
