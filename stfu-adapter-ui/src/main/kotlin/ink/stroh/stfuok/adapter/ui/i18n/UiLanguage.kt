package ink.stroh.stfuok.adapter.ui.i18n

import java.util.Locale

/** The one place that holds the UI language (spec/12, DEC Q137); fixed to German until a second language exists. */
data class UiLanguage(val tag: String) {
    val locale: Locale get() = Locale.forLanguageTag(tag)
}
