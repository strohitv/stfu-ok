package ink.stroh.stfuok.playlistservice.app.start

import org.springframework.context.ConfigurableApplicationContext

/** PS7c item 18 (DEC Q315 a): ends the service as Ctrl+C does; the control program asks for it through the API. */
fun interface ServiceStop {
    fun stop()
}

/**
 * Closes the context on its own thread: the graceful shutdown (PS5) lets the asking request answer first, a running
 * task run finish, then the lock is freed and the process ends.
 */
class ContextStop(private val context: ConfigurableApplicationContext) : ServiceStop {
    override fun stop() {
        Thread.ofPlatform().name("stfu-ok-playlistservice-stop").start { context.close() }
    }
}
