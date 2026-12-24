package ink.stroh.stfuok.playlistservice.adapter.persistence

import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/**
 * PS3 P5, like DEC Q75: the database choice in [NAME] in the instance folder, read once at start and never required.
 * Command-line and environment values win over it. It never holds the password. Since PS5 (P3, R2) the one settings
 * file of the service, which holds the other service keys too.
 */
object ServicePropertiesFile {
    const val NAME = "playlistservice.properties"

    /** Looks a key up in [configuration] first, then in the file of [folder] (when it exists). */
    fun lookup(configuration: (String) -> String?, folder: Path): (String) -> String? {
        val file = folder.resolve(NAME)
        val values = Properties()
        if (Files.isRegularFile(file)) Files.newBufferedReader(file).use(values::load)
        return { key -> configuration(key) ?: values.getProperty(key) }
    }
}
