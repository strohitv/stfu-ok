package ink.stroh.stfuok.instance

import java.io.IOException
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import java.nio.file.Files
import java.nio.file.Path

/**
 * The running app listens on "instance.sock" in the data folder (DEC Q229); a new start sends one line, "show"
 * brings its window back. Only the same user can reach the folder; other lines are ignored.
 */
object InstanceChannel {
    const val SHOW = "show"
    private const val FILE = "instance.sock"
    private val log = System.getLogger(InstanceChannel::class.java.name)

    /** Listens on a daemon thread until closed; a stale socket file is replaced. Call only while holding the lock. */
    fun listen(folder: Path, onShow: (String) -> Unit): AutoCloseable {
        val path = folder.resolve(FILE)
        Files.deleteIfExists(path)
        val server = ServerSocketChannel.open(StandardProtocolFamily.UNIX).apply { bind(UnixDomainSocketAddress.of(path)) }
        Thread.ofPlatform().daemon().name("stfu-ok-instance").start {
            while (server.isOpen) {
                try {
                    server.accept().use { client ->
                        val message = read(client)
                        if (message == SHOW) onShow(message) else log.log(System.Logger.Level.INFO, "Ignored instance message {0}", message)
                    }
                } catch (_: IOException) {
                    // closed or a broken client: the loop checks whether the server is still open
                }
            }
        }
        return AutoCloseable {
            server.close()
            Files.deleteIfExists(path)
        }
    }

    /** Sends [message] to the running app; false when nobody listens. */
    fun send(folder: Path, message: String): Boolean = try {
        SocketChannel.open(UnixDomainSocketAddress.of(folder.resolve(FILE))).use { channel ->
            val bytes = ByteBuffer.wrap("$message\n".toByteArray())
            while (bytes.hasRemaining()) channel.write(bytes)
        }
        true
    } catch (_: IOException) {
        false
    }

    private fun read(client: SocketChannel): String {
        val buffer = ByteBuffer.allocate(64)
        val text = StringBuilder()
        while (client.read(buffer) > 0 && text.length < 64) {
            buffer.flip()
            text.append(Charsets.UTF_8.decode(buffer))
            buffer.clear()
        }
        return text.toString().trim()
    }
}
