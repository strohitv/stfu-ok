package ink.stroh.stfuok.adapter.ui.paths

import javafx.beans.property.IntegerProperty
import javafx.fxml.FXML
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.TextField
import java.util.ResourceBundle

/**
 * Controller of the dialog "Pfade bearbeiten" (DEC Q161, T6, T7), a Spring prototype without dependencies: the
 * dialog that opens it hands it the [PathEditModel], the directory chooser and the question for "x" through [bind].
 */
class PathsDialogController {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var runNotice: Label
    @FXML lateinit var list: ListView<String>
    @FXML lateinit var upButton: Button
    @FXML lateinit var downButton: Button
    @FXML lateinit var removeButton: Button
    @FXML lateinit var editBox: Node
    @FXML lateinit var directory: TextField
    @FXML lateinit var filter: TextField
    @FXML lateinit var template: ComboBox<String>
    @FXML lateinit var inactive: CheckBox
    @FXML lateinit var recursive: CheckBox
    @FXML lateinit var hidden: CheckBox
    @FXML lateinit var order: ComboBox<String>
    @FXML lateinit var move: CheckBox
    @FXML lateinit var moveTarget: TextField
    @FXML lateinit var chooseTargetButton: Button

    private lateinit var model: PathEditModel
    private lateinit var directories: Directories
    private lateinit var confirm: (String) -> Boolean

    fun bind(model: PathEditModel, directories: Directories, confirm: (String) -> Boolean) {
        this.model = model
        this.directories = directories
        this.confirm = confirm
        runNotice.visibleProperty().bind(model.runActive)
        runNotice.managedProperty().bind(model.runActive)
        list.items = model.entries
        list.selectionModel.selectedIndexProperty().addListener { _, _, index -> if (index.toInt() != model.selected.get()) model.select(index.toInt()) }
        model.selected.addListener { _, _, index -> if (list.selectionModel.selectedIndex != index.toInt()) list.selectionModel.clearAndSelect(index.toInt()) }
        upButton.disableProperty().bind(model.canMoveUp.not())
        downButton.disableProperty().bind(model.canMoveDown.not())
        removeButton.disableProperty().bind(model.editable.not())
        editBox.disableProperty().bind(model.editable.not())
        directory.textProperty().bindBidirectional(model.directory)
        filter.textProperty().bindBidirectional(model.filter)
        template.items = model.templateChoices
        follow(template, model.template)
        order.items.setAll(model.orderChoices)
        follow(order, model.order)
        inactive.selectedProperty().bindBidirectional(model.inactive)
        recursive.selectedProperty().bindBidirectional(model.recursive)
        hidden.selectedProperty().bindBidirectional(model.hidden)
        hidden.disableProperty().bind(recursive.selectedProperty().not())
        move.selectedProperty().bindBidirectional(model.move)
        moveTarget.textProperty().bindBidirectional(model.moveTarget)
        moveTarget.disableProperty().bind(move.selectedProperty().not())
        chooseTargetButton.disableProperty().bind(move.selectedProperty().not())
    }

    /** A combo box shows the choice at the model's index and writes the chosen index back. */
    private fun follow(combo: ComboBox<String>, index: IntegerProperty) {
        combo.selectionModel.select(index.get())
        index.addListener { _, _, value -> if (combo.selectionModel.selectedIndex != value.toInt()) combo.selectionModel.select(value.toInt()) }
        combo.selectionModel.selectedIndexProperty().addListener { _, _, value -> if (value.toInt() >= 0) index.set(value.toInt()) }
    }

    private val window get() = list.scene?.window

    @FXML fun addDirectory() = model.add(directories.choose(window, null))

    @FXML fun moveUp() = model.moveUp()

    @FXML fun moveDown() = model.moveDown()

    @FXML fun remove() = model.remove()

    /** "x" asks first (DEC Q161, deliberate difference to the old dialog). */
    @FXML fun removeAll() {
        if (confirm(resources.getString("paths.dialog.removeAll.confirm"))) model.removeAll()
    }

    @FXML fun chooseDirectory() {
        directories.choose(window, directory.text)?.let(model.directory::set)
    }

    @FXML fun chooseTarget() {
        directories.choose(window, moveTarget.text)?.let(model.moveTarget::set)
    }

    @FXML fun markAllAsUploaded() = model.markAllAsUploaded()

    @FXML fun save() = model.save()

    @FXML fun cancel() = model.cancel()
}
