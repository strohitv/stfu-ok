package ink.stroh.stfuok.playlistservice.app.settings

import ink.stroh.stfuok.playlistservice.adapter.persistence.ServicePropertiesFile
import org.springframework.core.env.ConfigurableEnvironment

/** PS5 P5, DEC Q309: the settings that change while the service runs. */
class RuntimeSettings(
    private val environment: ConfigurableEnvironment,
    private val writer: SettingsFileWriter,
    private val applyLogLevel: (LogLevel) -> Unit,
) {
    data class Values(val logLevel: LogLevel, val logLevelOverridden: Boolean, val setupQuestion: SetupQuestion, val setupQuestionOverridden: Boolean)

    @Volatile
    private var settings = ServiceSettings.from(environment::getProperty)

    fun current(): Values = Values(settings.logLevel, overridden(ServiceSettings.LOG_LEVEL), settings.setupQuestion, overridden(ServiceSettings.SETUP_QUESTION))

    /** Changes the given values; nothing changes when one is invalid. */
    @Synchronized
    fun change(logLevel: String? = null, setupQuestion: String? = null) {
        val given = listOfNotNull(logLevel?.let { ServiceSettings.LOG_LEVEL to it }, setupQuestion?.let { ServiceSettings.SETUP_QUESTION to it }).toMap()
        val current = settings
        // Read like at start, with the new values on top: an invalid one throws before anything changed.
        val changed = ServiceSettings.from { key -> given[key] ?: valueOf(key, current) }
        given.keys.forEach { key -> writer.set(key, valueOf(key, changed)!!.lowercase()) }
        if (changed.logLevel != current.logLevel) applyLogLevel(changed.logLevel)
        settings = changed
    }

    /** The two runtime keys from the values in memory, the others from the environment. */
    private fun valueOf(key: String, values: ServiceSettings): String? = when (key) {
        ServiceSettings.LOG_LEVEL -> values.logLevel.name
        ServiceSettings.SETUP_QUESTION -> values.setupQuestion.name
        else -> environment.getProperty(key)
    }

    /** Whether a start argument or an environment variable sets [key]: a change in the file then waits for them. */
    private fun overridden(key: String): Boolean = environment.propertySources
        .takeWhile { it.name != ServicePropertiesFile.NAME }
        .filter { it.name != ATTACHED }
        .any { it.containsProperty(key) }

    private companion object {
        /** Spring Boot's view of all other sources; it holds every key. */
        const val ATTACHED = "configurationProperties"
    }
}
