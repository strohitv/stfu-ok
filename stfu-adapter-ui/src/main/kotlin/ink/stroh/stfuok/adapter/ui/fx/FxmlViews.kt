package ink.stroh.stfuok.adapter.ui.fx

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.application.Platform
import javafx.fxml.FXMLLoader
import javafx.scene.Parent

/**
 * Loads the FXML views under [root] (spec/04): texts written as %key come from the UI bundle, controllers from
 * [controllers], which the app wires to the Spring context (prototype controllers with injected inbound ports).
 * Views are loaded only on the JavaFX Application Thread.
 */
class FxmlViews(
    private val messages: UiMessages,
    private val root: String = "/ui/",
    private val controllers: (Class<*>) -> Any,
) {
    fun load(view: String): Parent {
        check(Platform.isFxApplicationThread()) { "views are loaded on the JavaFX Application Thread only" }
        val location = FxmlViews::class.java.getResource("$root$view.fxml") ?: error("no view $root$view.fxml")
        return FXMLLoader(location, messages.bundle, null, controllers).load()
    }
}
