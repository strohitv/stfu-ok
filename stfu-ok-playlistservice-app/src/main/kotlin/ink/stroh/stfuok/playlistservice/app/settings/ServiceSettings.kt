package ink.stroh.stfuok.playlistservice.app.settings

/** The service's settings (PS5 P4). */
data class ServiceSettings(
    val port: Int,
    val reachableFromOtherComputers: Boolean,
    val tls: TlsSource,
    val logLevel: LogLevel,
    val setupQuestion: SetupQuestion,
) {
    companion object {
        const val PREFIX = "stfu.playlistservice"
        const val PORT = "$PREFIX.server.port"
        const val REACHABLE = "$PREFIX.server.reachable-from-other-computers"
        const val LOG_LEVEL = "$PREFIX.log-level"
        const val SETUP_QUESTION = "$PREFIX.setup-question"
        const val DEFAULT_PORT = 45892

        /** Reads the settings through [property] (Spring's environment: start arguments, environment, file). */
        fun from(property: (String) -> String?): ServiceSettings {
            fun value(key: String) = property(key)?.trim()?.takeIf { it.isNotEmpty() }
            return ServiceSettings(
                port = value(PORT)?.toInt() ?: DEFAULT_PORT,
                reachableFromOtherComputers = value(REACHABLE)?.toBoolean() ?: false,
                tls = TlsSource.SelfSigned,
                logLevel = value(LOG_LEVEL)?.let { LogLevel.valueOf(it.uppercase()) } ?: LogLevel.INFO,
                setupQuestion = value(SETUP_QUESTION)?.let { SetupQuestion.valueOf(it.uppercase()) } ?: SetupQuestion.ASK,
            )
        }
    }
}

/** Where the HTTPS certificate comes from (PS5 P6). */
sealed interface TlsSource {
    data object SelfSigned : TlsSource
}

enum class LogLevel { TRACE, DEBUG, INFO, WARN, ERROR }

/** Whether PS9's first-start question is asked; only stored here. */
enum class SetupQuestion { ASK, NEVER }
