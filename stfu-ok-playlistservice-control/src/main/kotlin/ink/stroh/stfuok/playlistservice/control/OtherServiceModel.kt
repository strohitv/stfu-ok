package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.Connected
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/**
 * DEC Q314 (c): "anderer Dienst" in the settings: address, access key and the remembered certificate, tested with
 * the values entered (like stfu-ok, PS7b P5). An unknown certificate asks [askTrust]; a changed one is refused with
 * [warn]; another address forgets the certificate. Client calls on [worker], properties on [fx].
 */
class OtherServiceModel(
    private val texts: ControlTexts,
    private val errors: ErrorTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val clients: (PlaylistServiceConnection) -> PlaylistServiceClient,
) {
    val address: StringProperty = SimpleStringProperty("")
    val accessKey: StringProperty = SimpleStringProperty("")
    val fingerprint: ObjectProperty<String?> = SimpleObjectProperty()
    val testResult: StringProperty = SimpleStringProperty("")

    val certificate: StringBinding = Bindings.createStringBinding(
        { texts.text("other.certificate", fingerprint.get() ?: texts.text("other.certificate.none")) },
        fingerprint,
    )

    /** Asked on the JavaFX thread: trust this certificate? */
    var askTrust: (String) -> Boolean = { false }

    /** Shows a warning on the JavaFX thread. */
    var warn: (String) -> Unit = {}

    init {
        address.addListener { _, _, _ -> forget() }
    }

    fun forget() = fingerprint.set(null)

    fun testConnection() {
        testResult.set(texts.text("other.testing"))
        val connection = PlaylistServiceConnection(address.get().trim(), accessKey.get(), fingerprint.get())
        worker.execute {
            val answer = clients(connection).testConnection()
            fx.execute { show(answer) }
        }
    }

    private fun show(answer: ClientResult<Connected>) {
        val error = when (answer) {
            is ClientResult.Success -> return testResult.set(texts.text("other.connected", answer.value.version))
            is ClientResult.Failure -> answer.error
        }
        testResult.set(
            when (error) {
                is ClientError.UnknownCertificate -> {
                    if (askTrust(texts.text("other.trust.question", error.fingerprint, error.subject))) {
                        fingerprint.set(error.fingerprint)
                        return testConnection()
                    }
                    texts.text("other.notTrusted")
                }
                is ClientError.CertificateChanged -> {
                    warn(texts.text("other.changed.warning", error.remembered, error.presented))
                    texts.text("other.changed")
                }
                else -> errors.text(error)
            },
        )
    }
}
