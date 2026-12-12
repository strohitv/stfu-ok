package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The selection component (DEC F4): the mechanism per OS, and Failed instead of exceptions. */
class NativeDirectoryChangeSourceTest {
    private val nothing = object : DirectoryListener {
        override fun changed(change: FileChange) = Unit
        override fun overflow() = Unit
        override fun unavailable(reason: String) = Unit
    }

    private fun mechanism(os: String) = NativeDirectoryChangeSource.forOs(os, Runnable::run).use { it.mechanism }

    @Test
    fun linuxUsesInotify() = assertEquals("inotify", mechanism("Linux"))

    @Test
    fun windowsUsesReadDirectoryChanges() = assertEquals("ReadDirectoryChangesW", mechanism("Windows 11"))

    @Test
    fun macOsUsesFsEvents() = assertEquals("FSEvents", mechanism("Mac OS X"))

    /** The binding loads CoreServices only when watching; elsewhere that fails, and the core polls. */
    @Test
    fun fsEventsFailsWhereCoreServicesCannotBeLoaded() {
        if (System.getProperty("os.name").lowercase().startsWith("mac")) return
        val directory = System.getProperty("java.io.tmpdir")

        val registration = FsEventsDirectoryChangeSource(Runnable::run).use { it.watch(directory, true, nothing) }

        assertTrue(registration is WatchRegistration.Failed && "FSEvents" in registration.reason, "$registration")
    }

    @Test
    fun anotherSystemHasNoNativeMechanismAndEveryWatchFails() {
        val source = NativeDirectoryChangeSource.forOs("FreeBSD", Runnable::run)

        val registration = source.watch("/videos", true, nothing)

        assertEquals("none", source.mechanism)
        assertTrue(registration is WatchRegistration.Failed && "FreeBSD" in registration.reason, "$registration")
    }

    @Test
    fun anExceptionOfTheMechanismBecomesFailedWithItsReason() {
        val throwing = object : DirectoryChangeSource {
            override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration =
                throw IllegalStateException("broken")
        }

        val registration = NativeDirectoryChangeSource("test", throwing).watch("/videos", true, nothing)

        assertTrue(registration is WatchRegistration.Failed && "broken" in registration.reason, "$registration")
    }
}
