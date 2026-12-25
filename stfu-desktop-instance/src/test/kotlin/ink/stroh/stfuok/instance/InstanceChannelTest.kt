package ink.stroh.stfuok.instance

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q229: a new start tells the running app "show" through a Unix domain socket in the data folder. */
class InstanceChannelTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun theHolderReceivesShowAndIgnoresOtherMessages() {
        val received = LinkedBlockingQueue<String>()
        InstanceChannel.listen(folder) { received += it }.use {
            val sent = listOf(InstanceChannel.send(folder, "hallo"), InstanceChannel.send(folder, InstanceChannel.SHOW))

            assertEquals(listOf(true, true), sent)
            assertEquals(InstanceChannel.SHOW, received.poll(10, TimeUnit.SECONDS))
            assertEquals(null, received.poll(200, TimeUnit.MILLISECONDS))
        }
    }

    /** A socket file left by a crashed instance is replaced; without a listener sending fails. */
    @Test
    fun aStaleSocketIsReplacedAndNoListenerMeansNotSent() {
        val unsent = InstanceChannel.send(folder, InstanceChannel.SHOW)
        Files.writeString(folder.resolve("instance.sock"), "")
        val received = LinkedBlockingQueue<String>()

        InstanceChannel.listen(folder) { received += it }.use {
            InstanceChannel.send(folder, InstanceChannel.SHOW)

            assertEquals(false, unsent)
            assertEquals(InstanceChannel.SHOW, received.poll(10, TimeUnit.SECONDS))
        }
    }
}
