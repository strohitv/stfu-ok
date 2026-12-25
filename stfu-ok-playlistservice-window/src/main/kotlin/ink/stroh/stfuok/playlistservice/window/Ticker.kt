package ink.stroh.stfuok.playlistservice.window

import java.time.Duration

/** Repeats an action (PS7a P6: the tasks every 60 s); the host gives a real one, tests a manual one. */
fun interface Ticker {
    /** Runs [action] every [period] until the answer is closed. */
    fun every(period: Duration, action: Runnable): AutoCloseable
}
