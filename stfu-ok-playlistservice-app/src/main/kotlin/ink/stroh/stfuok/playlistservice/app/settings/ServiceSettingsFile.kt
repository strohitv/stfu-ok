package ink.stroh.stfuok.playlistservice.app.settings

import ink.stroh.stfuok.playlistservice.adapter.persistence.ServicePropertiesFile
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.PropertiesPropertySource
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/**
 * PS5 P3: playlistservice.properties in the instance folder, the lowest source: start arguments and environment
 * variables win over it. It is optional and never created here.
 */
object ServiceSettingsFile {
    fun file(folder: Path): Path = folder.resolve(ServicePropertiesFile.NAME)

    fun addTo(environment: ConfigurableEnvironment, folder: Path) {
        val file = file(folder)
        if (!Files.isRegularFile(file)) return
        val values = Properties().also { properties -> Files.newBufferedReader(file).use(properties::load) }
        environment.propertySources.addLast(PropertiesPropertySource(ServicePropertiesFile.NAME, values))
    }
}
