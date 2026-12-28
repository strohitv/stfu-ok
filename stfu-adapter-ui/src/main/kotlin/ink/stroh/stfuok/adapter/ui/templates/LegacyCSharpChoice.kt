package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.binding.Bindings
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/**
 * Legacy C# Support in the templates window (DEC X12, CS6): the box of the expert mode, kept apart so that it can be
 * removed later (DEC Q358).
 */
class LegacyCSharpChoice(
    private val support: LegacyCSharpSupportPort?,
    windows: Boolean,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext,
) {
    /** CS6 P2, DEC Q362: the box and its line are shown on Windows only. */
    val available: BooleanProperty = SimpleBooleanProperty(windows)

    /** CS6 P4, P5: the checking text or the message of the check while the box is ticked; "" otherwise. */
    val message: StringProperty = SimpleStringProperty("")

    /** "Legacy C# Support": the template's flag; a change of the scripts (CS6 P3). */
    val ticked: BooleanProperty = SimpleBooleanProperty(false)

    /** CS6 P7: the tab "C#-Standardfunktionen (read-only)", on Windows while the box is ticked. */
    val functionsShown: BooleanProperty = SimpleBooleanProperty(false).apply { bind(available.and(ticked)) }

    /** CS6 P8 (analysis/17 P4): with the box the list holds assemblies, so its tab, button and chooser say so. */
    val jarsTitle: StringProperty = text("templates.scripting.assemblies", "templates.scripting.jars")
    val addJarText: StringProperty = text("templates.scripting.addAssembly", "templates.scripting.addJar")
    val chooserTitle: StringProperty = text("templates.choose.assembly", "templates.choose.jar")
    val chooserFilter: ObjectProperty<String?> = SimpleObjectProperty<String?>(null).apply {
        bind(Bindings.`when`(ticked).then("*.dll").otherwise(null as String?))
    }

    private fun text(ticked: String, unticked: String): StringProperty = SimpleStringProperty().apply {
        bind(Bindings.`when`(this@LegacyCSharpChoice.ticked).then(messages.text(ticked)).otherwise(messages.text(unticked)))
    }

    /** CS6 P4: the check's answer, read once per window; it depends on the installation, not on the template. */
    private var answer: LegacyCSharpCheck? = null
    private var asking = false

    init {
        ticked.addListener { _, _, _ -> show() }
    }

    /** On the JavaFX thread: the message for the box as it is now; the first ticked box asks off the JavaFX thread. */
    private fun show() {
        val known = answer
        when {
            !ticked.get() || support == null -> message.set("")
            known != null -> message.set(LegacyCSharpTexts.message(known, messages))
            else -> {
                message.set(messages.text("legacyCSharp.checking"))
                if (!asking) ask(support)
            }
        }
    }

    private fun ask(support: LegacyCSharpSupportPort) {
        asking = true
        core.execute {
            val read = (support.requirements(caller) as? UseCaseResult.Success)?.value
            fx.execute {
                asking = false
                answer = read
                if (read != null) show()
            }
        }
    }
}
