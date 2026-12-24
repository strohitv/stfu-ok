package ink.stroh.stfuok.playlistservice.app.settings

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * PS5 P5: writes one key of playlistservice.properties, keeping the other lines (comments too) as they are. The file
 * is replaced atomically: a temporary file in the same folder, then a move.
 */
class SettingsFileWriter(private val folder: Path) {
    /** [value] must be a plain word (the API writes only levels and choices), so nothing needs escaping. */
    fun set(key: String, value: String) {
        require(PLAIN.matches(value)) { "Only plain values are written to the settings file" }
        val file = ServiceSettingsFile.file(folder)
        val lines = if (Files.exists(file)) Files.readAllLines(file) else emptyList()
        val pattern = Regex("^\\s*${Regex.escape(key)}\\s*[=:].*")
        val changed = if (lines.any(pattern::matches)) lines.map { if (pattern.matches(it)) "$key=$value" else it } else lines + "$key=$value"
        val temporary = Files.createTempFile(folder, "playlistservice", ".tmp")
        Files.writeString(temporary, changed.joinToString("\n", postfix = "\n"))
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private companion object {
        val PLAIN = Regex("[A-Za-z0-9_.-]+")
    }
}
