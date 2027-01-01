package ink.stroh.stfuok.adapter.ui.i18n

import java.util.Locale

/** The one place that holds the UI language (spec/12, DEC Q137, X3): German or English. */
data class UiLanguage(val tag: String) {
    val locale: Locale get() = Locale.forLanguageTag(tag)

    companion object {
        /** The languages the app has texts for, in the order the settings offer them. */
        val SUPPORTED = listOf("de", "en")

        /** DEC Q241: the [stored] language when it is supported, else German on a German [system], otherwise English. */
        fun atStart(stored: String?, system: Locale): UiLanguage = UiLanguage(
            stored?.takeIf { it in SUPPORTED } ?: if (system.language == "de") "de" else "en",
        )
    }
}
