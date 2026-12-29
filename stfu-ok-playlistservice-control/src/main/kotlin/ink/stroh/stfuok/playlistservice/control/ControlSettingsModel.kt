package ink.stroh.stfuok.playlistservice.control

import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.nio.file.Path

/**
 * The program's settings dialog (DEC Q314 c, Q316, Q317, Q320): the service on this computer (its folder and JAR)
 * or another one ([otherService]), and the language. Empty fields mean the defaults; an empty key field keeps the
 * stored key. JavaFX thread only; [onSaved] gets what was stored.
 */
class ControlSettingsModel(
    private val file: ControlSettingsFile,
    private val key: OtherServiceKey,
    val otherService: OtherServiceModel,
    private val autostart: Autostart? = null,
    /** DEC Q319 (a): the command for the login start, null when the program does not run from a JAR. */
    private val autostartCommand: List<String>? = null,
) {
    /** DEC Q319 (a): read from the system (the autostart file), not from control.properties. */
    val startWithLogin: BooleanProperty = SimpleBooleanProperty()
    val startWithLoginAvailable: BooleanProperty = SimpleBooleanProperty(autostart != null && autostartCommand != null)

    val serviceFolder: StringProperty = SimpleStringProperty("")
    val serviceJar: StringProperty = SimpleStringProperty("")
    val language: StringProperty = SimpleStringProperty("")

    /** AC4b P1 (DEC X11): "Darstellung"; [onSaved] tells it, so every window switches at once. */
    val appearance: javafx.beans.property.ObjectProperty<ink.stroh.stfuok.keys.Palettes.Choice> =
        javafx.beans.property.SimpleObjectProperty(ink.stroh.stfuok.keys.Palettes.Choice.SYSTEM)

    /** DEC Q271 (a): "Kein Tray-Symbol sichtbar". */
    val noTray: BooleanProperty = SimpleBooleanProperty()

    /** DEC Q318: notices of failed tasks (on by default). */
    val notices: BooleanProperty = SimpleBooleanProperty(true)

    /** PS11 (DEC Q373 a, Q374): start the service on this computer when the window opens. */
    val startWithWindow: BooleanProperty = SimpleBooleanProperty()

    /** "anderer Dienst" instead of the service on this computer. */
    val other: BooleanProperty = SimpleBooleanProperty()

    var onSaved: (ControlSettings) -> Unit = {}

    /** Shows why something could not be stored. */
    var onError: (String) -> Unit = {}

    fun load() {
        val stored = file.load()
        serviceFolder.set(stored.serviceFolder?.toString().orEmpty())
        serviceJar.set(stored.serviceJar?.toString().orEmpty())
        language.set(stored.language.orEmpty())
        appearance.set(stored.appearance)
        other.set(stored.service == ServiceMode.OTHER)
        noTray.set(stored.noTray)
        notices.set(!stored.noticesOff)
        startWithWindow.set(stored.startWithWindow)
        otherService.address.set(stored.otherAddress)
        otherService.fingerprint.set(stored.otherFingerprint)
        otherService.accessKey.set("")
        startWithLogin.set(autostart?.isOn() == true)
    }

    fun save() {
        val settings = ControlSettings(
            serviceFolder = serviceFolder.get().pathOrNull(),
            language = language.get().trim().ifEmpty { null },
            service = if (other.get()) ServiceMode.OTHER else ServiceMode.LOCAL,
            otherAddress = otherService.address.get().trim(),
            otherFingerprint = otherService.fingerprint.get(),
            serviceJar = serviceJar.get().pathOrNull(),
            noTray = noTray.get(),
            noticesOff = !notices.get(),
            appearance = appearance.get(),
            startWithWindow = startWithWindow.get(),
        )
        otherService.accessKey.get().takeIf { it.isNotEmpty() }?.let { typed ->
            key.save(typed).onFailure { return onError(it.message.orEmpty()) }
        }
        file.save(settings)
        autostart?.let { system ->
            val wanted = startWithLogin.get()
            if (wanted != system.isOn()) {
                val command = autostartCommand
                if (wanted && command != null) system.switchOn(command) else if (!wanted) system.switchOff()
            }
        }
        onSaved(settings)
    }

    private fun String.pathOrNull(): Path? = trim().takeIf { it.isNotEmpty() }?.let(Path::of)
}
