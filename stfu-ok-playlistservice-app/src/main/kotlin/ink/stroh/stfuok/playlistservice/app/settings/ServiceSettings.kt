package ink.stroh.stfuok.playlistservice.app.settings

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/** The service's settings (PS5 P4). */
data class ServiceSettings(
    val port: Int,
    val reachableFromOtherComputers: Boolean,
    val tls: TlsSource,
    val logLevel: LogLevel,
    val setupQuestion: SetupQuestion,
) {
    companion object {
        const val PREFIX = "stfuok.playlistservice"
        const val PORT = "$PREFIX.server.port"
        const val REACHABLE = "$PREFIX.server.reachable-from-other-computers"
        const val LOG_LEVEL = "$PREFIX.log-level"
        const val SETUP_QUESTION = "$PREFIX.setup-question"
        const val TLS_CERTIFICATE = "$PREFIX.tls.certificate"
        const val TLS_PRIVATE_KEY = "$PREFIX.tls.private-key"
        const val TLS_KEYSTORE = "$PREFIX.tls.keystore"
        const val TLS_KEYSTORE_PASSWORD_FILE = "$PREFIX.tls.keystore-password-file"
        const val TLS_KEYSTORE_PASSWORD_VARIABLE = "STFUOK_PLAYLISTSERVICE_TLS_KEYSTORE_PASSWORD"
        const val DEFAULT_PORT = 45892

        /** PS5 P6: a PEM pair or a keystore when given, else the self-signed certificate. */
        private fun tls(value: (String) -> String?): TlsSource {
            val certificate = value(TLS_CERTIFICATE)
            val privateKey = value(TLS_PRIVATE_KEY)
            val keystore = value(TLS_KEYSTORE)
            if (keystore != null && (certificate != null || privateKey != null)) {
                throw ServiceSettingsException("Either $TLS_CERTIFICATE and $TLS_PRIVATE_KEY or $TLS_KEYSTORE, not both")
            }
            if (keystore != null) return TlsSource.Keystore(Path.of(keystore), keystorePassword(value))
            if (certificate == null && privateKey == null) return TlsSource.SelfSigned
            if (certificate == null) throw ServiceSettingsException("$TLS_PRIVATE_KEY is set, but $TLS_CERTIFICATE is not")
            if (privateKey == null) throw ServiceSettingsException("$TLS_CERTIFICATE is set, but $TLS_PRIVATE_KEY is not")
            return TlsSource.Pem(Path.of(certificate), Path.of(privateKey))
        }

        /** Like the database password (PS3 P5): the environment variable, else the password file, else none. */
        private fun keystorePassword(value: (String) -> String?): String {
            value(TLS_KEYSTORE_PASSWORD_VARIABLE)?.let { return it }
            val file = value(TLS_KEYSTORE_PASSWORD_FILE)?.let(Path::of) ?: return ""
            return try {
                Files.readString(file).trimEnd('\r', '\n')
            } catch (_: IOException) {
                throw ServiceSettingsException("The keystore password file $file ($TLS_KEYSTORE_PASSWORD_FILE) cannot be read")
            }
        }

        private inline fun <reified E : Enum<E>> enumValue(key: String, text: String): E =
            enumValues<E>().firstOrNull { it.name.equals(text, ignoreCase = true) }
                ?: invalid(key, text, "one of " + enumValues<E>().joinToString(", ") { it.name.lowercase() })

        private fun invalid(key: String, value: String, expected: String): Nothing =
            throw ServiceSettingsException("Invalid value '$value' for $key: expected $expected")

        /** Reads the settings through [property] (Spring's environment: start arguments, environment, file). */
        fun from(property: (String) -> String?): ServiceSettings {
            fun value(key: String) = property(key)?.trim()?.takeIf { it.isNotEmpty() }
            return ServiceSettings(
                port = value(PORT)?.let { text -> text.toIntOrNull()?.takeIf { it in 1..65535 } ?: invalid(PORT, text, "a port from 1 to 65535") }
                    ?: DEFAULT_PORT,
                reachableFromOtherComputers = value(REACHABLE)?.let { text ->
                    text.lowercase().toBooleanStrictOrNull() ?: invalid(REACHABLE, text, "true or false")
                } ?: false,
                tls = tls(::value),
                logLevel = value(LOG_LEVEL)?.let { enumValue<LogLevel>(LOG_LEVEL, it) } ?: LogLevel.INFO,
                setupQuestion = value(SETUP_QUESTION)?.let { enumValue<SetupQuestion>(SETUP_QUESTION, it) } ?: SetupQuestion.ASK,
            )
        }
    }
}

/** Where the HTTPS certificate comes from (PS5 P6). */
sealed interface TlsSource {
    data object SelfSigned : TlsSource

    data class Pem(val certificate: Path, val privateKey: Path) : TlsSource

    /** A PKCS12 keystore; [password] is never shown. */
    data class Keystore(val file: Path, val password: String) : TlsSource {
        override fun toString() = "Keystore(file=$file)"
    }
}

enum class LogLevel { TRACE, DEBUG, INFO, WARN, ERROR }

/** Whether PS9's first-start question is asked; only stored here. */
enum class SetupQuestion { ASK, NEVER }

/** A setting that cannot be used: the start is refused with [message] (key and value, never a password). */
class ServiceSettingsException(message: String) : IllegalArgumentException(message)
