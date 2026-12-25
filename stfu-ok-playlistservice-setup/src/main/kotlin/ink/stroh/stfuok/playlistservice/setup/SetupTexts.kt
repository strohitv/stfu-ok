package ink.stroh.stfuok.playlistservice.setup

import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/** The setup's texts from i18n/playlistservice-setup (German base, English), without fallback (DEC Q135, Q328). */
class SetupTexts(val locale: Locale) {
    private val bundle = ResourceBundle.getBundle(BASE_NAME, locale, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES))

    fun text(key: String, vararg arguments: Any): String = MessageFormat(bundle.getString(key), locale).format(arguments)

    companion object {
        const val BASE_NAME = "i18n/playlistservice-setup"

        /** DEC Q328 (a): German on a German system, else English. */
        fun forSystem(locale: Locale = Locale.getDefault()) = SetupTexts(if (locale.language == "de") Locale.GERMAN else Locale.ENGLISH)
    }
}
