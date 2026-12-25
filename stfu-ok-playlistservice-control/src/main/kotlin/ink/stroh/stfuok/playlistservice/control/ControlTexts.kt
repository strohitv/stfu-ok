package ink.stroh.stfuok.playlistservice.control

import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/** The control program's texts from i18n/playlistservice-control (German base, English), without fallback (DEC Q135). */
class ControlTexts(val locale: Locale) {
    val bundle: ResourceBundle = ResourceBundle.getBundle(BASE_NAME, locale, NO_FALLBACK)

    fun text(key: String, vararg arguments: Any): String = MessageFormat(bundle.getString(key), locale).format(arguments)

    companion object {
        const val BASE_NAME = "i18n/playlistservice-control"
        private val NO_FALLBACK = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)

        /** DEC Q320 (a), like stfu-ok (Q241): the stored language, else German on a German system, else English. */
        fun languageAtStart(stored: String?, system: Locale): Locale = when (stored ?: system.language) {
            "de" -> Locale.GERMAN
            else -> Locale.ENGLISH
        }
    }
}
