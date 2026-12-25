package ink.stroh.stfuok.playlistservice.control

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Properties

/** DEC Q317: what the control program keeps; null means the default (the service's own folder, the system language). */
data class ControlSettings(
    val serviceFolder: Path? = null,
    val language: String? = null,
)

/** The settings in control.properties in the program's folder; written to a temporary file first, then moved. */
class ControlSettingsFile(private val folder: Path) {
    private val file = folder.resolve(FILE_NAME)

    fun load(): ControlSettings {
        val properties = Properties()
        if (Files.isRegularFile(file)) Files.newBufferedReader(file).use(properties::load)
        return ControlSettings(
            serviceFolder = properties.text(SERVICE_FOLDER)?.let(Path::of),
            language = properties.text(LANGUAGE),
        )
    }

    fun save(settings: ControlSettings) {
        val properties = Properties()
        settings.serviceFolder?.let { properties.setProperty(SERVICE_FOLDER, it.toString()) }
        settings.language?.let { properties.setProperty(LANGUAGE, it) }
        Files.createDirectories(folder)
        val temporary = Files.createTempFile(folder, FILE_NAME, ".tmp")
        Files.newBufferedWriter(temporary).use { properties.store(it, "STFU-OK Playlistservice") }
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun Properties.text(key: String) = getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        const val FILE_NAME = "control.properties"
        private const val SERVICE_FOLDER = "service.folder"
        private const val LANGUAGE = "language"
    }
}
