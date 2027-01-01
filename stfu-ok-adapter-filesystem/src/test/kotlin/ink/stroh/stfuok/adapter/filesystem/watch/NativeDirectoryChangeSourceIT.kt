package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.testkit.DirectoryChangeSourceContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.nio.file.Files

/** The contract on the native mechanism of the OS the test runs on (DEC F2, F4): Linux here, Windows and macOS in CI. */
class NativeDirectoryChangeSourceIT : DirectoryChangeSourceContract() {
    private val source = NativeDirectoryChangeSource.forOs(System.getProperty("os.name"), Runnable::run)

    override fun createSource(): DirectoryChangeSource = source

    @AfterEach
    fun close() = source.close()

    /** A native watch belongs to the directory that was there; a new one under the same name needs a new watch. */
    @Test
    fun aDirectoryDeletedAndCreatedAgainIsUnavailable() {
        val videos = directory("videos")
        val recorder = watch(videos)

        Files.delete(videos)
        Files.createDirectory(videos)

        recorder.await("unavailable") { it == "unavailable" }
    }
}
