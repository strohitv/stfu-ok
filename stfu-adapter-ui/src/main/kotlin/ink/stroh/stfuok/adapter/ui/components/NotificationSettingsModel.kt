package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * The view model of [NotificationSettingsEditor] (old W6 tab "Benachrichtigungen", DEC Q194-Q196): desktop and mail
 * flags of the four events in the old order (found, started, finished, failed) and the mail receiver. Plain flags only.
 * JavaFX thread only.
 */
class NotificationSettingsModel(messages: UiMessages) {
    /** The labels of the four event rows. */
    val events: List<String> = EVENT_KEYS.map { messages.text("notificationSettings.event.$it") }

    val desktop: List<BooleanProperty> = List(EVENT_KEYS.size) { SimpleBooleanProperty(false) }
    val mail: List<BooleanProperty> = List(EVENT_KEYS.size) { SimpleBooleanProperty(false) }

    /** "E-Mail-Empfänger:" */
    val receiver: StringProperty = SimpleStringProperty("")

    /** DEC Q194: the mail parts only with the global mail login (DEC Q97); else [mailHint] shows. */
    val mailEnabled: BooleanProperty = SimpleBooleanProperty(false)
    val mailHint: String = messages.text("notificationSettings.mailHint")

    fun fill(desktop: List<Boolean>, mail: List<Boolean>, receiver: String, mailLogin: Boolean) {
        this.desktop.zip(desktop).forEach { (property, on) -> property.set(on) }
        this.mail.zip(mail).forEach { (property, on) -> property.set(on) }
        this.receiver.set(receiver)
        mailEnabled.set(mailLogin)
    }

    fun desktopFlags(): List<Boolean> = desktop.map { it.get() }

    fun mailFlags(): List<Boolean> = mail.map { it.get() }

    private companion object {
        val EVENT_KEYS = listOf("found", "started", "finished", "failed")
    }
}
