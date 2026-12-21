package ink.stroh.stfuok.playlistservice.core.port.inbound

/** Inbound port: the service app starts the task timer once at start (DEC Q300). */
fun interface ServiceStartPort {
    /** Runs the tasks that became due while the service was off and schedules the others. */
    fun start()
}
