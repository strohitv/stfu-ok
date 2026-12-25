package ink.stroh.stfuok.core.domain

/** The answer of "Verbindung testen" (PS7b P3, P5, DEC Q277). */
sealed interface ConnectionTestResult {
    data class Connected(val version: String, val trust: ServiceTrust) : ConnectionTestResult

    /** No trust yet: the user may trust [fingerprint] (trust on first use). */
    data class UnknownCertificate(val fingerprint: String, val subject: String) : ConnectionTestResult

    /** The service presents another certificate than the remembered one: refused (DEC Q277). */
    data class CertificateChanged(val remembered: String, val presented: String) : ConnectionTestResult

    data class Failed(val kind: ConnectionFailure, val detail: String? = null) : ConnectionTestResult
}

/** Why the service was trusted: the system's trust store or the remembered fingerprint. */
enum class ServiceTrust { SYSTEM, FINGERPRINT }

enum class ConnectionFailure { INVALID_ADDRESS, UNREACHABLE, ACCESS_DENIED, INCOMPATIBLE_VERSION, SERVICE_ERROR, UNEXPECTED_ANSWER }
