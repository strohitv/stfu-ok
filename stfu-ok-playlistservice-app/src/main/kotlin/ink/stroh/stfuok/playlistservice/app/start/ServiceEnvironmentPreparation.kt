package ink.stroh.stfuok.playlistservice.app.start

import ink.stroh.stfuok.playlistservice.adapter.persistence.ServiceFolder
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettingsException
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettingsFile
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource
import java.nio.file.Path

/**
 * Prepares Spring's environment before anything else runs (PS5 P3, P8, P9): finds the instance folder, claims it
 * (one service per folder) and adds the settings file below start arguments and environment variables.
 */
class ServiceEnvironmentPreparation(private val osName: String, private val home: String, private val variables: Map<String, String>) {
    private companion object {
        const val DEFAULTS = "playlistservice-defaults"
    }

    private var lock: InstanceLock? = null

    fun prepare(environment: ConfigurableEnvironment) {
        val folder: Path = ServiceFolder.of(environment::getProperty, osName, home, variables)
        lock = InstanceLock.claim(folder)
            ?: throw ServiceStartException("Another STFU-OK Playlistservice already runs with the instance folder $folder")
        try {
            ServiceSettingsFile.addTo(environment, folder)
            val settings = ServiceSettings.from(environment::getProperty)
            environment.propertySources.addLast(MapPropertySource(DEFAULTS, defaults(folder, settings)))
        } catch (failure: ServiceSettingsException) {
            release()
            throw ServiceStartException(failure.message.orEmpty())
        }
    }

    /** Spring Boot's own keys that follow from the service settings; the lowest source. */
    private fun defaults(folder: Path, settings: ServiceSettings): Map<String, Any> = mapOf(
        // P9: English log in the instance folder, 10 files of 10 MB.
        "logging.file.name" to folder.resolve("logs").resolve("playlistservice.log").toString(),
        "logging.level.root" to settings.logLevel.name,
        "logging.logback.rollingpolicy.max-file-size" to "10MB",
        "logging.logback.rollingpolicy.total-size-cap" to "100MB",
        // P10, PS3: the service migrates its own database; Spring Boot's Flyway must not do it a second time.
        "spring.flyway.enabled" to "false",
        // P1: a stop lets running requests and the running task finish, at most 30 s.
        "server.shutdown" to "graceful",
        "spring.lifecycle.timeout-per-shutdown-phase" to "30s",
        // P11: no stack trace in any answer.
        "server.error.include-stacktrace" to "never",
    )

    /** Gives the instance folder free again (the context closed, or the start failed). */
    fun release() {
        lock?.close()
        lock = null
    }
}

/** The service cannot start; [message] is the one English line the user sees. */
class ServiceStartException(message: String) : RuntimeException(message)
