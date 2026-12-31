package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.domain.ServiceTrust
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditPlaylistServiceConnection
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionCheck
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/**
 * The group "Playlistservice" of the settings dialog (DEC Q289, PS7b P5, P6). The key field starts empty: an empty
 * field keeps the stored key, its prompt tells whether one is stored. Another address forgets the certificate.
 * JavaFX thread only.
 */
class PlaylistServiceGroup(
    private val connection: PlaylistServiceConnectionPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext,
    /** Shows a warning dialog on the JavaFX thread (the settings dialog's error dialog). */
    private val warn: (String) -> Unit,
) {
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

    /** The answer of the last "Verbindung testen". */
    val testResult: StringProperty = SimpleStringProperty("")

    /** Asks the trust-on-first-use question on the JavaFX thread (DEC Q277); the dialog shows a confirmation. */
    var askTrust: (String) -> Boolean = { false }

    init {
        address.addListener { _, _, _ -> forget() }
    }

    /** "Vergessen": the next test asks again; only "Speichern" stores it (PS7b P5). */
    fun forget() = fingerprint.set(null)

    /** "Verbindung testen" with the values in the dialog (PS7b P5); the port runs on the core executor. */
    fun testConnection() {
        testResult.set(messages.text("settings.playlistService.testing"))
        val check = PlaylistServiceConnectionCheck(address.get(), fingerprint.get(), accessKey.get().ifEmpty { null })
        core.execute {
            val answer = connection.testConnection(caller, check)
            fx.execute { show(answer) }
        }
    }

    private fun show(answer: UseCaseResult<ConnectionTestResult>) {
        val result = when (answer) {
            is UseCaseResult.Success -> answer.value
            is UseCaseResult.Failure -> return testResult.set(refusal(answer.error))
        }
        testResult.set(
            when (result) {
                is ConnectionTestResult.Connected -> messages.text(
                    if (result.trust == ServiceTrust.SYSTEM) "settings.playlistService.connected.system" else "settings.playlistService.connected.fingerprint",
                    result.version,
                )
                is ConnectionTestResult.UnknownCertificate -> {
                    if (askTrust(messages.text("settings.playlistService.trust.question", result.fingerprint, result.subject))) {
                        fingerprint.set(result.fingerprint)
                        return testConnection()
                    }
                    messages.text("settings.playlistService.notTrusted")
                }
                is ConnectionTestResult.CertificateChanged -> {
                    warn(messages.text("settings.playlistService.changed.warning", result.remembered, result.presented))
                    messages.text("settings.playlistService.changed")
                }
                is ConnectionTestResult.Failed -> messages.text("settings.playlistService.failure.${result.kind}", result.detail.orEmpty())
            },
        )
    }

    /** The text of a refusal; INVALID_SETTING names the field by its label (DEC P2). */
    internal fun refusal(error: UseCaseError): String =
        if (error.code == ErrorCode.INVALID_SETTING) {
            messages.text("settings.playlistService.invalid", messages.text("settings.field.${error.parameters.first()}"))
        } else {
            messages.text(error.message)
        }

    /** What "Speichern" stores; an empty key field keeps the stored key (PS7b P6). */
    internal fun edit() = EditPlaylistServiceConnection(enabled.get(), address.get(), fingerprint.get(), accessKey.get().ifEmpty { null })

    internal fun fill(view: PlaylistServiceConnectionView) {
        enabled.set(view.enabled)
        address.set(view.address)
        accessKey.set("")
        accessKeyPrompt.set(messages.text(if (view.keyStored) "settings.playlistService.accessKey.stored" else "settings.playlistService.accessKey.notStored"))
        fingerprint.set(view.trustedFingerprint)
    }
}
