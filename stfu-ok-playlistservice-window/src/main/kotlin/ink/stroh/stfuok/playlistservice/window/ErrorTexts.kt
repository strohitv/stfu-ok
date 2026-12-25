package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.client.ClientError

/** PS7a P5, P8: the texts of the client's errors. */
class ErrorTexts(private val texts: WindowTexts) {

    /** The text of any error for a message: the connection state, else the service's code (P8). */
    fun text(error: ClientError): String = connectionState(error) ?: when (error) {
        is ClientError.ServiceError ->
            if (texts.bundle.containsKey("error.${error.code}")) texts.text("error.${error.code}", error.detail) else texts.text("error.general", error.code, error.detail)
        else -> error.toString()
    }

    /** The last error of a task (PS2 P4 codes), with the service's detail. */
    fun taskError(code: String, detail: String): String {
        val text = if (texts.bundle.containsKey("taskError.$code")) texts.text("taskError.$code") else texts.text("taskError.unknown", code)
        return if (detail.isBlank()) text else texts.text("taskError.withDetail", text, detail)
    }

    /** The state text of a connection error, or null for an error of the work itself (a service error). */
    fun connectionState(error: ClientError): String? = when (error) {
        is ClientError.Unreachable -> texts.text("status.unreachable", error.reason)
        is ClientError.UnknownCertificate -> texts.text("status.certificateUnknown", error.fingerprint)
        is ClientError.CertificateChanged -> texts.text("status.certificateChanged", error.remembered, error.presented)
        ClientError.AccessDenied -> texts.text("status.accessDenied")
        is ClientError.IncompatibleVersion ->
            texts.text("status.incompatible", error.serviceVersion, error.serviceApiVersion.toString(), error.clientApiVersion.toString())
        is ClientError.InvalidAddress -> texts.text("status.invalidAddress", error.address)
        is ClientError.UnexpectedAnswer -> texts.text("status.unexpectedAnswer", error.status.toString())
        is ClientError.ServiceError -> null
    }
}
