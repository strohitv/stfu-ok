package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.ConnectionTestResult

/** Outbound port: checks and tests a connection to the playlist service (PS7b P3); the adapter uses the PS6 client. */
interface PlaylistServiceConnector {
    /** Whether the client accepts [address] (host[:port] or an https address, PS6). */
    fun isValidAddress(address: String): Boolean

    /** Connects to [address] with [accessKey], trusting [trustedFingerprint] when the system does not (DEC Q277). */
    fun test(address: String, accessKey: String, trustedFingerprint: String?): ConnectionTestResult
}
