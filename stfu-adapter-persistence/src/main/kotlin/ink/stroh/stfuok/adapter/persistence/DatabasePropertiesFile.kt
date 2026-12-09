package ink.stroh.stfuok.adapter.persistence

import org.springframework.boot.EnvironmentPostProcessor
import org.springframework.boot.SpringApplication
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.PropertiesPropertySource
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/**
 * spec/11 "small configuration file", DEC Q75: the database choice in [FILE_NAME] beside the SQLite file (the folder
 * of stfu.database.file, else the stfu-ok application data folder), read once at startup. It never holds the password.
 */
class DatabasePropertiesFile : EnvironmentPostProcessor {
    override fun postProcessEnvironment(environment: ConfigurableEnvironment, application: SpringApplication) {
        val file = databaseFile(environment).toAbsolutePath().resolveSibling(FILE_NAME)
        if (!Files.isRegularFile(file)) return
        val properties = Properties().apply { Files.newBufferedReader(file).use(::load) }
        environment.propertySources.addLast(PropertiesPropertySource("$FILE_NAME [$file]", properties))
    }

    private fun databaseFile(environment: ConfigurableEnvironment): Path =
        environment.getProperty("${DatabaseSettings.PREFIX}.file")?.takeIf { it.isNotBlank() }?.let(Path::of)
            ?: DatabaseLocation.defaultFile(System.getProperty("os.name"), System.getProperty("user.home"), System.getenv())

    companion object {
        const val FILE_NAME = "database.properties"
    }
}
