package ink.stroh.stfuok.adapter.ui.paths

import javafx.fxml.FXML
import javafx.scene.control.Label
import javafx.scene.control.ListView
import java.util.ResourceBundle

/**
 * Controller of the tab "Zu überwachende Pfade" (DEC Q161, Q163), a Spring prototype: the read-only list of the
 * connected channel's directories, or the hint without a channel. Follows the events until the view leaves its scene.
 */
class PathsController(private val model: PathListModel) {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var list: ListView<WatchPathRow>
    @FXML lateinit var notSignedIn: Label

    @FXML
    fun initialize() {
        list.items = model.rows
        list.setCellFactory { WatchPathCell(resources) }
        notSignedIn.visibleProperty().bind(model.signedIn.not())
        notSignedIn.managedProperty().bind(notSignedIn.visibleProperty())
        list.sceneProperty().addListener { _, _, scene -> if (scene == null) model.stop() }
        model.start()
    }
}
