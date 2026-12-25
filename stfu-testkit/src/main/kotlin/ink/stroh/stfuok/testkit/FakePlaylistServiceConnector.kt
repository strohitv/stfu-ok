package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector

/** The connector fake (PS7b P3): the address rules of the PS6 client in short; [next] answers the next test. */
class FakePlaylistServiceConnector : PlaylistServiceConnector {
    var next: ConnectionTestResult? = null

    /** Address, key and fingerprint of the last test. */
    var lastTest: List<String?>? = null
        private set

    override fun isValidAddress(address: String): Boolean {
        if (address.isBlank() || address.any(Char::isWhitespace)) return false
        val rest = if ("://" in address) address.removePrefix("https://").takeUnless { it == address } ?: return false else address
        val hostAndPort = rest.substringBefore('/')
        val port = hostAndPort.substringAfterLast(':', "").takeUnless { hostAndPort.endsWith(']') }
        return hostAndPort.isNotEmpty() && (port.isNullOrEmpty() || port.toIntOrNull() in 1..65535)
    }

    override fun test(address: String, accessKey: String, trustedFingerprint: String?): ConnectionTestResult {
        lastTest = listOf(address, accessKey, trustedFingerprint)
        return requireNotNull(next.also { next = null }) { "no answer set" }
    }
}
