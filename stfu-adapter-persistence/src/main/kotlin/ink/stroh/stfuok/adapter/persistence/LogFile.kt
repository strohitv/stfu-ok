package ink.stroh.stfuok.adapter.persistence

import org.springframework.boot.EnvironmentPostProcessor
import org.springframework.boot.SpringApplication
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource
import java.nio.file.Path

/**
 * DEC Q112: Spring Boot's rolling log file in the folder [FOLDER] beside the SQLite file (the folder of
 * stfu.database.file, else the stfu-ok application data folder). Runs before the logging system starts.
 */
class LogFile : EnvironmentPostProcessor {
    override fun postProcessEnvironment(environment: ConfigurableEnvironment, application: SpringApplication) {
        if (environment.containsProperty(PROPERTY) || environment.containsProperty(FOLDER_PROPERTY)) return
        val file = databaseFile(environment).toAbsolutePath().resolveSibling(FOLDER).resolve(FILE_NAME)
        environment.propertySources.addLast(MapPropertySource("stfu-ok log file", mapOf(PROPERTY to file.toString())))
    }

    private fun databaseFile(environment: ConfigurableEnvironment): Path =
        environment.getProperty("${DatabaseSettings.PREFIX}.file")?.takeIf { it.isNotBlank() }?.let(Path::of)
            ?: DatabaseLocation.defaultFile(System.getProperty("os.name"), System.getProperty("user.home"), System.getenv())

    companion object {
        const val PROPERTY = "logging.file.name"
        const val FOLDER_PROPERTY = "logging.file.path"
        const val FOLDER = "logs"
        const val FILE_NAME = "stfu-ok.log"
    }
}
