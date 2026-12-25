package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.ConnectionFailure
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.domain.ServiceTrust
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector

/**
 * The connector fake (PS7b P3): the address rules of the PS6 client in short, a service with [ACCESS_KEY] and
 * [VERSION] behind every valid address; [next] answers the next test instead.
 */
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
        next?.let { answer -> return answer.also { next = null } }
        return when {
            !isValidAddress(address) -> ConnectionTestResult.Failed(ConnectionFailure.INVALID_ADDRESS, address)
            accessKey != ACCESS_KEY -> ConnectionTestResult.Failed(ConnectionFailure.ACCESS_DENIED)
            else -> ConnectionTestResult.Connected(VERSION, if (trustedFingerprint == null) ServiceTrust.SYSTEM else ServiceTrust.FINGERPRINT)
        }
    }

    companion object {
        const val ACCESS_KEY = "fake-access-key"
        const val VERSION = "1.0.0-fake"
    }
}
