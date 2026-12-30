package ink.stroh.stfuok.mock

import javafx.collections.FXCollections
import javafx.stage.Stage
import javafx.stage.Window
import kotlin.test.Test
import kotlin.test.assertEquals

/** CS7a1 test 9 (P10, DEC Q391): the mock's windows say so, so the two JARs are never mixed up. */
class MockTitlesTest {
    @Test
    fun everyWindowsTitleEndsWithMockAlsoATitleSetLaterAndNeverTwice() {
        val titles = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            val earlier = Stage().apply { title = "stfu-ok" }
            windows += earlier
            MockTitles.install(windows)
            val later = Stage().apply { title = "Einstellungen" }
            windows += later
            val first = listOf(earlier.title, later.title)
            earlier.title = "STFU-OK"
            later.title = "Einstellungen (Mock)"
            first + listOf(earlier.title, later.title)
        }

        assertEquals(listOf("stfu-ok (Mock)", "Einstellungen (Mock)", "STFU-OK (Mock)", "Einstellungen (Mock)"), titles)
    }
}
