package ink.stroh.stfuok.playlistservice.window

import java.util.concurrent.Executor

/**
 * PS7a P6: runs the window's client calls one after another on [threads], whatever executor the host gives: a slow
 * call delays the next, two never overlap.
 */
class SerialExecutor(private val threads: Executor) : Executor {
    private val log = System.getLogger(SerialExecutor::class.java.name)
    private val queue = ArrayDeque<Runnable>()
    private var running = false

    override fun execute(command: Runnable) {
        synchronized(queue) {
            queue.addLast(command)
            if (running) return
            running = true
        }
        threads.execute(::drain)
    }

    private fun drain() {
        while (true) {
            val next = synchronized(queue) {
                queue.removeFirstOrNull() ?: run {
                    running = false
                    null
                }
            } ?: return
            try {
                next.run()
            } catch (failure: RuntimeException) {
                // One failed piece of work must not stop the ones after it.
                log.log(System.Logger.Level.WARNING, "A playlist service window call failed", failure)
            }
        }
    }
}
