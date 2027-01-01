package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.notifications.DesktopMessage
import java.nio.file.Path
import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/** The title and the plain text of a desktop notification. */
data class DesktopText(val title: String, val text: String) {
    fun message() = DesktopMessage(title, text)
}

/** The desktop texts from the bundle i18n/desktop (analysis/07 1.3, DEC E4) in the app's language (DEC X3, Q243). */
object DesktopTexts {
    /** The language of the app, set once at start; German until then. */
    @Volatile
    var language: Locale = Locale.GERMAN

    fun of(notification: VideoNotification, locale: Locale = language): DesktopText {
        val bundle = ResourceBundle.getBundle("i18n/desktop", locale, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES))
        val event = notification.event
        val name = notification.details.title.ifBlank { Path.of(notification.videoFile).fileName?.toString().orEmpty() }
        return DesktopText(bundle.getString("desktop.$event.title"), MessageFormat(bundle.getString("desktop.$event.text"), locale).format(arrayOf(name)))
    }
}
