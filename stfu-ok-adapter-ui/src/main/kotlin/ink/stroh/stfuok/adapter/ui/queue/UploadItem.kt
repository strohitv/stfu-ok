package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.beans.value.ChangeListener
import javafx.collections.SetChangeListener
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.CheckMenuItem
import javafx.scene.control.Label
import javafx.scene.control.MenuButton
import javafx.scene.control.MenuItem
import javafx.scene.control.ProgressBar
import javafx.scene.image.ImageView
import javafx.scene.layout.HBox
import java.util.ResourceBundle

/**
 * One entry of the upload queue (spec/04, analysis/02 C2): an fx:root component from upload-item.fxml, presentation
 * only. It shows the [UploadItemViewModel] it is bound to; the list's cells reuse it for other entries.
 */
class UploadItem(bundle: ResourceBundle) : HBox() {
    /** The thumbnail's spoken name, {0} the video's title (AC3 P3). */
    private val thumbnailName = bundle.getString("a11y.thumbnail")

    /** For FXML and Scene Builder: the app's bundle. */
    constructor() : this(UiBundle.current)

    @FXML lateinit var thumbnail: ImageView
    @FXML lateinit var noThumbnail: Label
    @FXML lateinit var title: Label
    @FXML lateinit var progress: ProgressBar
    @FXML lateinit var status: Label
    @FXML lateinit var detail: Label
    @FXML lateinit var actions: MenuButton
    @FXML lateinit var startItem: MenuItem
    @FXML lateinit var pauseItem: MenuItem
    @FXML lateinit var continueItem: MenuItem
    @FXML lateinit var skipItem: CheckMenuItem
    @FXML lateinit var resetItem: MenuItem
    @FXML lateinit var cancelItem: MenuItem
    @FXML lateinit var moveUpItem: MenuItem
    @FXML lateinit var moveDownItem: MenuItem
    @FXML lateinit var removeItem: MenuItem
    @FXML lateinit var editItem: MenuItem

    /** A menu entry was chosen for the bound view model. */
    var onAction: (UploadItemViewModel, ItemAction) -> Unit = { _, _ -> }

    /** "Überspringen" was switched on or off for the bound view model. */
    var onSkip: (UploadItemViewModel, Boolean) -> Unit = { _, _ -> }

    private var model: UploadItemViewModel? = null
    private val menu: Map<ItemAction, MenuItem> by lazy {
        mapOf(
            ItemAction.START to startItem, ItemAction.PAUSE to pauseItem, ItemAction.CONTINUE to continueItem,
            ItemAction.RESET to resetItem, ItemAction.CANCEL to cancelItem, ItemAction.MOVE_UP to moveUpItem,
            ItemAction.MOVE_DOWN to moveDownItem, ItemAction.REMOVE to removeItem, ItemAction.EDIT_DETAILS to editItem,
        )
    }
    private val actionsChanged = SetChangeListener<ItemAction> { showActions() }
    private val stateChanged = ChangeListener<String> { _, old, new -> styleClass.remove(old); styleClass.add(new) }

    init {
        FXMLLoader(UploadItem::class.java.getResource("/ui/components/upload-item.fxml"), bundle).apply {
            setRoot(this@UploadItem)
            setController(this@UploadItem)
        }.load<Any>()
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        menu.forEach { (action, entry) -> entry.setOnAction { model?.let { onAction(it, action) } } }
        // The check state is bound to the view model; a click asks for the opposite, the core's change then shows it.
        skipItem.setOnAction { model?.let { onSkip(it, !it.skipped.get()) } }
    }

    /** Shows [model], or nothing for null (an empty cell); the old view model is let go of. */
    fun bind(model: UploadItemViewModel?) {
        unbind()
        if (model == null) return
        title.textProperty().bind(model.title)
        status.textProperty().bind(model.status)
        detail.textProperty().bind(model.detail)
        progress.progressProperty().bind(model.progress)
        thumbnail.imageProperty().bind(model.thumbnail)
        noThumbnail.visibleProperty().bind(model.thumbnail.isNull)
        // AC3 P8, P3: read as the video's title and its state; the thumbnail with the title.
        accessibleTextProperty().bind(javafx.beans.binding.Bindings.concat(model.title, ", ", model.status))
        thumbnail.accessibleTextProperty().bind(
            javafx.beans.binding.Bindings.createStringBinding({ java.text.MessageFormat.format(thumbnailName, model.title.get()) }, model.title),
        )
        skipItem.selectedProperty().bind(model.skipped)
        skipItem.disableProperty().bind(model.skipEnabled.not())
        this.model = model
        model.actions.addListener(actionsChanged)
        model.styleClass.addListener(stateChanged)
        model.styleClass.get().takeIf { it.isNotBlank() }?.let(styleClass::add)
        showActions()
    }

    private fun showActions() = menu.forEach { (action, entry) -> entry.isVisible = model?.actions?.contains(action) == true }

    private fun unbind() {
        model?.let {
            it.actions.removeListener(actionsChanged)
            it.styleClass.removeListener(stateChanged)
            styleClass.remove(it.styleClass.get())
        }
        model = null
        showActions()
        skipItem.selectedProperty().unbind()
        skipItem.disableProperty().unbind()
        listOf(title, status, detail).forEach { it.textProperty().unbind(); it.text = "" }
        progress.progressProperty().unbind()
        progress.progress = 0.0
        thumbnail.imageProperty().unbind()
        thumbnail.image = null
        accessibleTextProperty().unbind()
        accessibleText = null
        thumbnail.accessibleTextProperty().unbind()
        thumbnail.accessibleText = null
        noThumbnail.visibleProperty().unbind()
        noThumbnail.isVisible = true
    }
}
