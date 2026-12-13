package ink.stroh.stfuok.adapter.ui.i18n

import java.util.ResourceBundle

/** The UI's texts from one ResourceBundle (spec/12, DEC Q135). */
class UiMessages(val bundle: ResourceBundle) {

    fun text(key: String): String = bundle.getString(key)

    companion object {
        fun load(language: UiLanguage, baseName: String): UiMessages = UiMessages(ResourceBundle.getBundle(baseName, language.locale))
    }
}
