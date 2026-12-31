package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.RadioButton
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/**
 * "Nach Upload in Playlist einfügen" (old W6 tab "Playlists", C3 later; DEC Q190-Q192, Q196): an fx:root component
 * from playlist-target-editor.fxml showing a [PlaylistTargetModel]. Presentation only.
 */
class PlaylistTargetEditor(bundle: ResourceBundle) : VBox() {
    /** For FXML and Scene Builder: the app's bundle. */
    constructor() : this(UiBundle.current)

    @FXML lateinit var add: CheckBox
    @FXML lateinit var playlist: ComboBox<String>
    @FXML lateinit var hint: Label
    @FXML lateinit var direct: RadioButton
    @FXML lateinit var viaService: RadioButton
    @FXML lateinit var serviceHint: Label

    init {
        FXMLLoader(PlaylistTargetEditor::class.java.getResource("/ui/components/playlist-target-editor.fxml"), bundle).apply {
            setRoot(this@PlaylistTargetEditor)
            setController(this@PlaylistTargetEditor)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
    }

    fun bind(model: PlaylistTargetModel) {
        add.selectedProperty().bindBidirectional(model.add)
        playlist.items = model.choices
        playlist.disableProperty().bind(model.choiceEnabled.not())
        playlist.selectionModel.select(model.selected.get())
        playlist.selectionModel.selectedIndexProperty().addListener { _, _, index -> model.selected.set(index.toInt()) }
        model.selected.addListener { _, _, index -> if (playlist.selectionModel.selectedIndex != index.toInt()) playlist.selectionModel.clearAndSelect(index.toInt()) }
        hint.text = model.hint
        hint.visibleProperty().bind(model.noPlaylists)
        hint.managedProperty().bind(model.noPlaylists)
        viaService.selectedProperty().bindBidirectional(model.viaService)
        direct.isSelected = !model.viaService.get()
        model.viaService.addListener { _, _, service -> direct.isSelected = !service }
        listOf(direct, viaService).forEach { it.disableProperty().bind(model.choiceEnabled.not()) }
        serviceHint.text = model.serviceHint
        serviceHint.visibleProperty().bind(model.serviceHintShown)
        serviceHint.managedProperty().bind(model.serviceHintShown)
    }
}
