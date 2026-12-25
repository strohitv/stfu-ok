package ink.stroh.stfuok.core.port.outbound

/** Outbound port: checks and tests a connection to the playlist service (PS7b P3); the adapter uses the PS6 client. */
interface PlaylistServiceConnector {
    /** Whether the client accepts [address] (host[:port] or an https address, PS6). */
    fun isValidAddress(address: String): Boolean
}
