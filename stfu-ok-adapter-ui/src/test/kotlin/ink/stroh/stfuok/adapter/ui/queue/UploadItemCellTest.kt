package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.collections.FXCollections
import javafx.scene.control.ListView
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/04: the queue's ListView reuses one UploadItem per cell, bound and unbound in updateItem. */
class UploadItemCellTest {
    private val bundle = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME).bundle

    @Test
    fun aCellShowsItsItemThroughOneReusedComponentAndEmptiesWithoutOne() {
        val shownItems = mutableListOf<Long>()
        val result = FxThread.run {
            val a = UploadItemViewModel(1).apply { title.set("A") }
            val b = UploadItemViewModel(2).apply { title.set("B") }
            val list = ListView(FXCollections.observableArrayList(a, b))
            val cell = UploadItemCell(bundle, { shownItems += it.entryId }, { _, _ -> }, { _, _ -> })
            cell.updateListView(list)
            cell.updateIndex(0)
            val first = cell.graphic as UploadItem
            val titleA = first.title.text
            cell.updateIndex(1)
            val same = cell.graphic === first
            val titleB = first.title.text
            cell.updateIndex(5)
            listOf(titleA, same, titleB, cell.graphic, first.title.text)
        }

        assertEquals(listOf("A", true, "B", null, ""), result)
        assertEquals(listOf(1L, 2L), shownItems)
    }
}
