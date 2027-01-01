package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.LegacyCSharpCheck

/** CS6 P5, P6: the texts of Legacy C# Support's check, in the templates window and the settings. */
object LegacyCSharpTexts {
    /** The message for [check]: "⚠", what is missing and what to do, and that the blocks stay empty; "" when met. */
    fun message(check: LegacyCSharpCheck, messages: UiMessages): String = when (check) {
        LegacyCSharpCheck.Met -> ""
        is LegacyCSharpCheck.Missing ->
            "$SIGN ${messages.text("legacyCSharp.missing.${check.requirement.name}", check.detail)} ${messages.text("legacyCSharp.until")}"
    }

    /** WCAG 1.4.1: the warning is never shown by its colour alone. */
    const val SIGN = "⚠"
}
