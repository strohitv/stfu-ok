package ink.stroh.stfuok.playlistservice.window

import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/**
 * PS7a P2: the window's texts from its own bundle (German base, English _en), with the no-fallback rules of stfu-ok
 * (DEC Q135): the JVM's default locale never takes part. Every text goes through MessageFormat in [locale].
 */
class WindowTexts(val locale: Locale) {
    val bundle: ResourceBundle = ResourceBundle.getBundle(BASE_NAME, locale, NO_FALLBACK)

    fun text(key: String, vararg arguments: Any): String = MessageFormat(bundle.getString(key), locale).format(arguments)

    companion object {
        const val BASE_NAME = "i18n/playlistservice-window"
        private val NO_FALLBACK = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)
    }
}
