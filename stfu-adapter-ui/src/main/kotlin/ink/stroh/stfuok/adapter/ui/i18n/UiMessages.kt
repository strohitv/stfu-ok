package ink.stroh.stfuok.adapter.ui.i18n

import ink.stroh.stfuok.core.port.inbound.Message
import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/**
 * The UI's texts from one ResourceBundle (spec/12, DEC Q135). The base file is German; a language with its own file
 * (messages_<lang>.properties) gets that file, every other language the base. The no-fallback Control keeps the JVM's
 * default locale out of the lookup, which ResourceBundle would otherwise try before the base. Every text goes through
 * MessageFormat in the language's [locale], so placeholders may be reordered and numbers and dates are formatted for
 * the language; a single quote in a text is written ''.
 */
class UiMessages(bundle: ResourceBundle, locale: Locale, private val baseName: String = BASE_NAME) {
    /** The current texts; they change with [switchTo] (DEC X5). */
    @Volatile
    var bundle: ResourceBundle = bundle
        private set

    @Volatile
    var locale: Locale = locale
        private set

    private val listeners = java.util.concurrent.CopyOnWriteArrayList<(Locale) -> Unit>()

    /** [listener] hears every switch to another language, on the caller's thread (the JavaFX thread in the app). */
    fun onSwitch(listener: (Locale) -> Unit) {
        listeners += listener
    }

    /** Uses [language] from now on (DEC X5, Q246); the language in use already changes nothing. */
    fun switchTo(language: UiLanguage) {
        if (language.locale == locale) return
        bundle = ResourceBundle.getBundle(baseName, language.locale, NO_FALLBACK)
        locale = language.locale
        listeners.forEach { it(locale) }
    }

    fun text(key: String, vararg arguments: Any): String = MessageFormat(bundle.getString(key), locale).format(arguments)

    /** A message key with parameters from the core (spec/09 rule 6). */
    fun text(message: Message): String = text(message.key, *message.parameters.toTypedArray())

    companion object {
        const val BASE_NAME = "i18n/messages"

        fun load(language: UiLanguage, baseName: String): UiMessages = UiMessages(ResourceBundle.getBundle(baseName, language.locale, NO_FALLBACK), language.locale, baseName)

        private val NO_FALLBACK = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)
    }
}
