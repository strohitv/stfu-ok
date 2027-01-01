package ink.stroh.stfuok.adapter.ui.i18n

import java.util.Locale
import java.util.ResourceBundle

/**
 * The UI bundle for components that FXML or Scene Builder create without arguments (spec/04). The app sets it from
 * its one UI language at start (DEC Q137); until then, and in Scene Builder, it is the German base.
 */
object UiBundle {
    @Volatile
    var current: ResourceBundle = ResourceBundle.getBundle(
        UiMessages.BASE_NAME, Locale.ROOT, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES),
    )

    /** Uses the texts of [messages] from now on and after each of its switches (DEC X5). */
    fun follow(messages: UiMessages) {
        current = messages.bundle
        messages.onSwitch { current = messages.bundle }
    }
}
