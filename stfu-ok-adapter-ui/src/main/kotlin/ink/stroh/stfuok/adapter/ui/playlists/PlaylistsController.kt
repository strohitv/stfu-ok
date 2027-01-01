package ink.stroh.stfuok.adapter.ui.playlists

import javafx.beans.property.ReadOnlyStringWrapper
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView

/** The view playlists.fxml (old W11): the rows of the [PlaylistsModel] and its refresh. */
class PlaylistsController {
    @FXML lateinit var explanation: Label
    @FXML lateinit var table: TableView<PlaylistRow>
    @FXML lateinit var titleColumn: TableColumn<PlaylistRow, String>
    @FXML lateinit var idColumn: TableColumn<PlaylistRow, String>
    @FXML lateinit var createdColumn: TableColumn<PlaylistRow, String>
    @FXML lateinit var refreshButton: Button

    fun bind(model: PlaylistsModel) {
        table.items = model.rows
        titleColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.title) }
        idColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.id) }
        createdColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.created) }
        refreshButton.setOnAction { model.refresh() }
    }
}
