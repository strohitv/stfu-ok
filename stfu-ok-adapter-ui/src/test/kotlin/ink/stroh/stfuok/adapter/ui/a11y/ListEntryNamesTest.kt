package ink.stroh.stfuok.adapter.ui.a11y

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.paths.WatchPathCell
import ink.stroh.stfuok.adapter.ui.paths.WatchPathRow
import ink.stroh.stfuok.adapter.ui.queue.UploadItemCell
import ink.stroh.stfuok.adapter.ui.queue.UploadItemViewModel
import ink.stroh.stfuok.core.domain.WatchPathId
import javafx.collections.FXCollections
import javafx.scene.Scene
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC3 test 10, P8: a screen reader reads a list's entries through their cells: the queue entry and the watched folder. */
class ListEntryNamesTest {
    private val bundle = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME).bundle

    /** On the JavaFX thread: the names of the shown cells of [list], empty cells left out. */
    private fun <T> names(list: ListView<T>): List<String?> {
        if (list.scene == null) Scene(list, 600.0, 400.0)
        list.applyCss()
        list.layout()
        return list.lookupAll(".list-cell").map { it as ListCell<*> }.filter { !it.isEmpty }.sortedBy { it.index }.map { it.accessibleText }
    }

    @Test
    fun aQueueEntryIsReadAsItsTitleAndState() {
        val names = FxThread.run {
            val model = UploadItemViewModel(1).apply {
                title.set("Mein Video")
                status.set("Lade Video hoch: 30 %")
            }
            val list = ListView(FXCollections.observableArrayList(model)).apply { setCellFactory { UploadItemCell(bundle, {}, { _, _ -> }, { _, _ -> }) } }
            val first = names(list)
            model.status.set("Fertig hochgeladen")
            first + names(list)
        }

        assertEquals(listOf("Mein Video, Lade Video hoch: 30 %", "Mein Video, Fertig hochgeladen"), names)
    }

    @Test
    fun aWatchedFolderIsReadAsItsPath() {
        val names = FxThread.run {
            val row = WatchPathRow(WatchPathId(4), "/videos/lp", "Filter: *.mp4", "Unterverzeichnisse: Ja", "Native Überwachung", "")
            names(ListView(FXCollections.observableArrayList(row)).apply { setCellFactory { WatchPathCell(bundle) } })
        }

        assertEquals(listOf("/videos/lp"), names)
    }
}
