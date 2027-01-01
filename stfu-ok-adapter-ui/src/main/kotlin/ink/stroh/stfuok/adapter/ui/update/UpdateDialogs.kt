package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.keys.WindowKeys
import ink.stroh.stfuok.core.port.inbound.InstallTiming
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window

/**
 * The Updater at start (old W13, DEC W3): checks once; an offer opens "Update verfügbar" over the owner. Links go to
 * [browser]; the hand-over closes the app through [exit]; [askTiming] asks the Q62 question. JavaFX thread only.
 */
class UpdateDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val model: UpdateModel,
    private val browser: (String) -> Unit,
    private val exit: () -> Unit,
    private val askTiming: (() -> InstallTiming?)? = null,
    private val stages: () -> Stage = ::Stage,
) {
    /** The shown offer and its owner; a language switch shows it again in the new language (DEC X5, Z8). */
    private var shown: Pair<Stage, Window?>? = null

    init {
        messages.onSwitch {
            shown?.let { (stage, owner) ->
                stage.hide()
                show(owner)
            }
        }
    }

    fun start(owner: Window?) {
        model.onLink = browser
        model.onExit = exit
        model.askTiming = askTiming ?: ::ask
        model.onOffer = { show(owner) }
        model.start()
    }

    private fun show(owner: Window?) {
        val (root, controller) = views.loadWithController<UpdateController>("update")
        val stage = stages().apply {
            title = messages.text("update.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        controller.show(model, NotesView(browser), later = stage::hide)
        WindowKeys.install(stage.scene, messages.locale)
        shown = stage to owner
        stage.setOnHidden { if (shown?.first === stage) shown = null }
        stage.show()
    }

    /** DEC Q62: "Jetzt installieren", "Nach den Uploads installieren" or "Abbrechen". */
    private fun ask(): InstallTiming? {
        val now = ButtonType(messages.text("update.ask.now"), ButtonBar.ButtonData.YES)
        val later = ButtonType(messages.text("update.ask.afterUploads"), ButtonBar.ButtonData.NO)
        val cancel = ButtonType(messages.text("update.ask.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE)
        val answer = Alert(Alert.AlertType.CONFIRMATION, messages.text("update.ask.text"), now, later, cancel).apply {
            title = messages.text("update.window.title")
            headerText = null
        }.showAndWait().orElse(cancel)
        return when (answer) {
            now -> InstallTiming.NOW
            later -> InstallTiming.AFTER_UPLOADS
            else -> null
        }
    }
}
