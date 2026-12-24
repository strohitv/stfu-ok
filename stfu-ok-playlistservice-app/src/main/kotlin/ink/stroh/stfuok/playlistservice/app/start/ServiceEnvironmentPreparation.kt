package ink.stroh.stfuok.playlistservice.app.start

import ink.stroh.stfuok.playlistservice.adapter.persistence.ServiceFolder
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettingsException
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettingsFile
import org.springframework.core.env.ConfigurableEnvironment
import java.nio.file.Path

/**
 * Prepares Spring's environment before anything else runs (PS5 P3, P8, P9): finds the instance folder, claims it
 * (one service per folder) and adds the settings file below start arguments and environment variables.
 */
class ServiceEnvironmentPreparation(private val osName: String, private val home: String, private val variables: Map<String, String>) {
    private var lock: InstanceLock? = null

    fun prepare(environment: ConfigurableEnvironment) {
        val folder: Path = ServiceFolder.of(environment::getProperty, osName, home, variables)
        lock = InstanceLock.claim(folder)
            ?: throw ServiceStartException("Another STFU-OK Playlistservice already runs with the instance folder $folder")
        try {
            ServiceSettingsFile.addTo(environment, folder)
            ServiceSettings.from(environment::getProperty)
        } catch (failure: ServiceSettingsException) {
            release()
            throw ServiceStartException(failure.message.orEmpty())
        }
    }

    /** Gives the instance folder free again (the context closed, or the start failed). */
    fun release() {
        lock?.close()
        lock = null
    }
}

/** The service cannot start; [message] is the one English line the user sees. */
class ServiceStartException(message: String) : RuntimeException(message)
