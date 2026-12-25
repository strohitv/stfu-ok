package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.instance.ShowRequests

/** The program's window (DEC Q302); a "show" from a second start brings it back (DEC X2). */
class ControlWindow(private val host: WindowHost, requests: ShowRequests) {
    init {
        requests.bind(::bringBack)
    }

    fun bringBack() {
        host.show()
        host.toFront()
    }
}
