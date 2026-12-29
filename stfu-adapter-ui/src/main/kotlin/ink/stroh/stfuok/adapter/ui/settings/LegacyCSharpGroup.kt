package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.adapter.ui.templates.LegacyCSharpTexts
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/**
 * Group "Legacy C# Support" of the settings (DEC X12, Q365, CS6 P9): the folder of the old installation and its check,
 * on Windows only (Q362); kept apart so that it can be removed later (DEC Q358).
 */
class LegacyCSharpGroup(
    private val support: LegacyCSharpSupportPort?,
    windows: Boolean,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext,
) {
    val available: BooleanProperty = SimpleBooleanProperty(windows && support != null)
    val folder: StringProperty = SimpleStringProperty("")

    /** The check of the saved folder: its message, or that the requirements are met. */
    val result: StringProperty = SimpleStringProperty("")

    /** The folder whose check was asked last (P4: not checked again). JavaFX thread. */
    private var checked: String? = null

    /** Reads the saved folder, then checks it; the check may take seconds (CS5 P3), so it does not hold the dialog. */
    fun read() {
        val support = support?.takeIf { available.get() } ?: return
        core.execute {
            val saved = (support.folder(caller) as? UseCaseResult.Success)?.value ?: return@execute
            fx.execute {
                folder.set(saved)
                checked = saved
                result.set(messages.text("legacyCSharp.checking"))
            }
            val check = (support.requirements(caller) as? UseCaseResult.Success)?.value ?: return@execute
            fx.execute { show(saved, check) }
        }
    }

    /**
     * BUG4: a folder entered in the group (chosen or typed) is checked at once, before it is saved; the check may take
     * seconds, so it runs on the core executor.
     */
    fun enter(entered: String) {
        val support = support?.takeIf { available.get() } ?: return
        folder.set(entered)
        if (entered == checked) return
        checked = entered
        result.set(messages.text("legacyCSharp.checking"))
        core.execute {
            val check = (support.check(caller, entered) as? UseCaseResult.Success)?.value ?: return@execute
            fx.execute { show(entered, check) }
        }
    }

    /** P3: only the answer for the folder checked last; an older one that comes late is dropped. JavaFX thread. */
    private fun show(folder: String, check: LegacyCSharpCheck) {
        if (folder == checked) result.set(text(check))
    }

    private fun text(check: LegacyCSharpCheck) = LegacyCSharpTexts.message(check, messages).ifEmpty { messages.text("legacyCSharp.met") }

    /** On the core executor, after the other settings: saves [folder] as given; gives the refusal, or null. */
    fun save(folder: String): UseCaseError? {
        val support = support?.takeIf { available.get() } ?: return null
        return (support.saveFolder(caller, folder) as? UseCaseResult.Failure)?.error
    }
}
