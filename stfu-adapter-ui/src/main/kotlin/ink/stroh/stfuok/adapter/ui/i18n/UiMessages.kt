package ink.stroh.stfuok.adapter.ui.i18n

import java.util.ResourceBundle

/**
 * The UI's texts from one ResourceBundle (spec/12, DEC Q135). The base file is German; a language with its own file
 * (messages_<lang>.properties) gets that file, every other language the base. The no-fallback Control keeps the JVM's
 * default locale out of the lookup, which ResourceBundle would otherwise try before the base.
 */
class UiMessages(val bundle: ResourceBundle) {

    fun text(key: String): String = bundle.getString(key)

    companion object {
        fun load(language: UiLanguage, baseName: String): UiMessages = UiMessages(ResourceBundle.getBundle(baseName, language.locale, NO_FALLBACK))

        private val NO_FALLBACK = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)
    }
}
