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
) {
    val serviceFolder: StringProperty = SimpleStringProperty("")
    val serviceJar: StringProperty = SimpleStringProperty("")
    val language: StringProperty = SimpleStringProperty("")

    /** DEC Q271 (a): "Kein Tray-Symbol sichtbar". */
    val noTray: BooleanProperty = SimpleBooleanProperty()

    /** DEC Q318: notices of failed tasks (on by default). */
    val notices: BooleanProperty = SimpleBooleanProperty(true)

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
        other.set(stored.service == ServiceMode.OTHER)
        noTray.set(stored.noTray)
        notices.set(!stored.noticesOff)
        otherService.address.set(stored.otherAddress)
        otherService.fingerprint.set(stored.otherFingerprint)
        otherService.accessKey.set("")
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
        )
        otherService.accessKey.get().takeIf { it.isNotEmpty() }?.let { typed ->
            key.save(typed).onFailure { return onError(it.message.orEmpty()) }
        }
        file.save(settings)
        onSaved(settings)
    }

    private fun String.pathOrNull(): Path? = trim().takeIf { it.isNotEmpty() }?.let(Path::of)
}
