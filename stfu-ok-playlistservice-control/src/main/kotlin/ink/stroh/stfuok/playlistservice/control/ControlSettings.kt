package ink.stroh.stfuok.playlistservice.control

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Properties

/** DEC Q314 (c): the service on this computer, or another one. */
enum class ServiceMode { LOCAL, OTHER }

/**
 * DEC Q317: what the control program keeps; null means the default (the service's own folder, the system language).
 * The access key of another service is in the OS credential store ([OtherServiceKey]), never here.
 */
data class ControlSettings(
    val serviceFolder: Path? = null,
    val language: String? = null,
    val service: ServiceMode = ServiceMode.LOCAL,
    val otherAddress: String = "",
    val otherFingerprint: String? = null,
    /** DEC Q316 (a): the service JAR for "Starten", else the one next to the program's JAR. */
    val serviceJar: Path? = null,
    /** DEC Q271 (a): "Kein Tray-Symbol sichtbar"; closing the window then asks. */
    val noTray: Boolean = false,
    /** DEC Q318: no notices of failed tasks (on by default). */
    val noticesOff: Boolean = false,
    /** AC4b P1 (DEC X11): "Darstellung". */
    val appearance: ink.stroh.stfuok.keys.Palettes.Choice = ink.stroh.stfuok.keys.Palettes.Choice.SYSTEM,
    /** PS11 (DEC Q373 a, Q374): start the service on this computer when the window opens; off by default. */
    val startWithWindow: Boolean = false,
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
            service = properties.text(SERVICE)?.let { value -> ServiceMode.entries.firstOrNull { it.name == value } } ?: ServiceMode.LOCAL,
            otherAddress = properties.text(OTHER_ADDRESS).orEmpty(),
            otherFingerprint = properties.text(OTHER_FINGERPRINT),
            serviceJar = properties.text(SERVICE_JAR)?.let(Path::of),
            noTray = properties.text(NO_TRAY).toBoolean(),
            noticesOff = properties.text(NOTICES_OFF).toBoolean(),
            appearance = properties.text(APPEARANCE)?.let { value -> ink.stroh.stfuok.keys.Palettes.Choice.entries.firstOrNull { it.name == value } }
                ?: ink.stroh.stfuok.keys.Palettes.Choice.SYSTEM,
            startWithWindow = properties.text(START_WITH_WINDOW).toBoolean(),
        )
    }

    fun save(settings: ControlSettings) {
        val properties = Properties()
        settings.serviceFolder?.let { properties.setProperty(SERVICE_FOLDER, it.toString()) }
        settings.language?.let { properties.setProperty(LANGUAGE, it) }
        properties.setProperty(SERVICE, settings.service.name)
        properties.setProperty(OTHER_ADDRESS, settings.otherAddress)
        settings.otherFingerprint?.let { properties.setProperty(OTHER_FINGERPRINT, it) }
        settings.serviceJar?.let { properties.setProperty(SERVICE_JAR, it.toString()) }
        properties.setProperty(NO_TRAY, settings.noTray.toString())
        properties.setProperty(NOTICES_OFF, settings.noticesOff.toString())
        properties.setProperty(APPEARANCE, settings.appearance.name)
        properties.setProperty(START_WITH_WINDOW, settings.startWithWindow.toString())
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
        private const val SERVICE = "service"
        private const val OTHER_ADDRESS = "otherService.address"
        private const val OTHER_FINGERPRINT = "otherService.fingerprint"
        private const val SERVICE_JAR = "service.jar"
        private const val NO_TRAY = "noTrayIcon"
        private const val NOTICES_OFF = "noFailureNotices"
        private const val APPEARANCE = "ui.appearance"
        private const val START_WITH_WINDOW = "service.startWithWindow"
    }
}
