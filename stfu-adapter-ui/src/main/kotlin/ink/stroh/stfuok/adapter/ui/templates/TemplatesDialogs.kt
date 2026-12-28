package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.keys.MenuEntries
import ink.stroh.stfuok.keys.WindowKeys
import javafx.scene.control.MenuBar
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.scene.control.TextInputDialog
import javafx.stage.FileChooser
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window
import javafx.event.Event
import javafx.stage.WindowEvent
import java.io.File

/**
 * Opens the window "Templates bearbeiten" (DEC Q171): a window-modal Stage over the main view's window, shown once the
 * templates are read. Closing it with unsaved changes asks first (old behavior). Errors, the name prompt, the
 * questions and the file chooser are dialogs. JavaFX thread only.
 */
class TemplatesDialogs(
    private val views: FxmlViews,
    private val messages: UiMessages,
    private val models: () -> TemplateEditModel,
    private val files: Files = Files { owner, title, initial, filter ->
        FileChooser().apply {
            this.title = title
            initial?.let(::File)?.parentFile?.takeIf { it.isDirectory }?.let { initialDirectory = it }
            filter?.let { extensionFilters += FileChooser.ExtensionFilter(it, it) }
        }.showOpenDialog(owner)?.absolutePath
    },
    private val ask: (String) -> String? = { question ->
        TextInputDialog().apply {
            title = messages.text("templates.question.title")
            headerText = null
            contentText = question
        }.showAndWait().orElse(null)?.takeIf { it.isNotBlank() }
    },
    private val confirm: (String) -> Boolean = { question ->
        Alert(Alert.AlertType.CONFIRMATION, question).apply {
            title = messages.text("templates.question.title")
            headerText = null
        }.showAndWait().orElse(null) == ButtonType.OK
    },
    private val showError: (String) -> Unit = { text ->
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = messages.text("templates.question.title")
            headerText = null
        }.show()
    },
    private val stages: () -> Stage = ::Stage,
) {
    fun open(owner: Window?) {
        val model = models()
        val (root, controller) = views.loadWithController<TemplatesController>("templates")
        controller.bind(model, files, ask, confirm)
        val stage = stages().apply {
            title = messages.text("templates.window.title")
            scene = Scene(root)
            owner?.let(::initOwner)
            initModality(Modality.WINDOW_MODAL)
            // KB4 P1: the window with the most fields starts maximized.
            isMaximized = true
        }
        stage.setOnCloseRequest { event ->
            if (model.dirty.get() && !confirm(messages.text("templates.question.unsaved"))) event.consume() else stage.hide()
        }
        // KB3 PC3: Esc closes the window as its close button does, with the same question about unsaved changes.
        val close = { Event.fireEvent(stage, WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST)) }
        WindowKeys.install(stage.scene, messages.locale, close = close)
        MenuEntries.wire(root.lookup(".menu-bar") as MenuBar, root, messages.locale, close = close)
        model.onOpen = stage::show
        model.onError = showError
        model.open()
    }
}
