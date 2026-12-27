package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.Label
import javafx.scene.control.ListCell
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/**
 * One watched directory in the tab (DEC Q161): an fx:root component from watch-path-item.fxml, presentation only.
 * It shows the texts of the [WatchPathRow] it gets; the list's cells reuse it for other rows.
 */
class WatchPathItem(bundle: ResourceBundle) : VBox() {
    /** For FXML and Scene Builder: the app's bundle. */
    constructor() : this(UiBundle.current)

    @FXML lateinit var directory: Label
    @FXML lateinit var details: Label
    @FXML lateinit var flags: Label
    @FXML lateinit var mode: Label
    @FXML lateinit var lastDetected: Label

    init {
        FXMLLoader(WatchPathItem::class.java.getResource("/ui/components/watch-path-item.fxml"), bundle).apply {
            setRoot(this@WatchPathItem)
            setController(this@WatchPathItem)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
    }

    fun show(row: WatchPathRow) {
        directory.text = row.directory
        details.text = row.details
        flags.text = row.flags
        mode.text = row.mode
        lastDetected.text = row.lastDetected
    }
}

/** A cell of the paths list: one [WatchPathItem] per cell, empty cells show nothing. */
class WatchPathCell(bundle: ResourceBundle) : ListCell<WatchPathRow>() {
    private val component = WatchPathItem(bundle)

    override fun updateItem(item: WatchPathRow?, empty: Boolean) {
        super.updateItem(item, empty)
        graphic = if (empty || item == null) null else component.also { it.show(item) }
        // AC3 P8: a screen reader reads the list's entry through its cell: the watched folder's path.
        accessibleText = if (empty || item == null) null else item.directory
    }
}
