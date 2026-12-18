package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.VideoNotification
import java.nio.file.Path
import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/** The title and the plain text of a desktop notification. */
data class DesktopText(val title: String, val text: String)

/** The German desktop texts from the bundle i18n/desktop (analysis/07 1.3, DEC E4). */
object DesktopTexts {
    private val bundle = ResourceBundle.getBundle("i18n/desktop", Locale.GERMAN, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES))

    fun of(notification: VideoNotification): DesktopText {
        val event = notification.event
        val name = notification.details.title.ifBlank { Path.of(notification.videoFile).fileName?.toString().orEmpty() }
        return DesktopText(bundle.getString("desktop.$event.title"), text("desktop.$event.text", name))
    }

    private fun text(key: String, vararg values: Any): String = MessageFormat(bundle.getString(key), Locale.GERMAN).format(values)
}
