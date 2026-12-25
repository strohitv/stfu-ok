package ink.stroh.stfuok.playlistservice.window

import java.util.concurrent.Executor

/** An executor that only queues; a test runs the queued work when it wants, so threading stays visible (PS7a 31). */
class QueueExecutor : Executor {
    private val queue = ArrayDeque<Runnable>()

    override fun execute(command: Runnable) {
        queue.addLast(command)
    }

    val pending: Int get() = queue.size

    /** Runs the queued work, also work queued while running. */
    fun runAll() {
        while (queue.isNotEmpty()) queue.removeFirst().run()
    }
}

/** Runs [worker] and [fx] until both are idle. */
fun settle(worker: QueueExecutor, fx: QueueExecutor) {
    while (worker.pending > 0 || fx.pending > 0) {
        worker.runAll()
        fx.runAll()
    }
}
