package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionView
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * The group "Playlistservice" of the settings dialog (DEC Q289, PS7b P5, P6). The key field starts empty: an empty
 * field keeps the stored key, its prompt tells whether one is stored. Another address forgets the certificate.
 * JavaFX thread only.
 */
class PlaylistServiceGroup(private val messages: UiMessages) {
    val enabled: BooleanProperty = SimpleBooleanProperty()
    val address: StringProperty = SimpleStringProperty("")
    val accessKey: StringProperty = SimpleStringProperty("")
    val accessKeyPrompt: StringProperty = SimpleStringProperty("")

    /** The remembered certificate's fingerprint, or null. */
    val fingerprint: ObjectProperty<String?> = SimpleObjectProperty()

    val certificate: StringBinding = Bindings.createStringBinding(
        { messages.text("settings.playlistService.certificate", fingerprint.get() ?: messages.text("settings.playlistService.certificate.none")) },
        fingerprint,
    )

    init {
        address.addListener { _, _, _ -> forget() }
    }

    /** "Vergessen": the next test asks again; only "Speichern" stores it (PS7b P5). */
    fun forget() = fingerprint.set(null)

    internal fun fill(view: PlaylistServiceConnectionView) {
        enabled.set(view.enabled)
        address.set(view.address)
        accessKey.set("")
        accessKeyPrompt.set(messages.text(if (view.keyStored) "settings.playlistService.accessKey.stored" else "settings.playlistService.accessKey.notStored"))
        fingerprint.set(view.trustedFingerprint)
    }
}
