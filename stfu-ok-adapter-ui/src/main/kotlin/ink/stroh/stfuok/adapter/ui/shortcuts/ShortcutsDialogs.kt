package ink.stroh.stfuok.adapter.ui.shortcuts

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.playlistservice.PlaylistServiceTexts
import ink.stroh.stfuok.keys.WindowKeys
import javafx.scene.Scene
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window
import java.util.Locale

/** Opens the overview "Tastenkürzel" (KB3 part E, "Hilfe / Support > Tastenkürzel", F1). JavaFX thread only. */
class ShortcutsDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val os: String = System.getProperty("os.name"),
    private val stages: () -> Stage = ::Stage,
    private val serviceTexts: (Locale, String) -> String = PlaylistServiceTexts::text,
) {
    fun open(owner: Window?) {
        val (root, controller) = views.loadWithController<ShortcutsController>("shortcuts")
        val stage = stages().apply {
            title = messages.text("shortcuts.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
        }
        controller.show(messages.locale, os, { serviceTexts(messages.locale, it) }, close = stage::hide)
        WindowKeys.install(stage.scene, messages.locale, os)
        stage.show()
    }
}
