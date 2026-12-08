package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.SearchOrder
import kotlin.test.Test
import kotlin.test.assertEquals

/** Per-directory settings of the AutoUploader (analysis/05 1.5). */
class WatchPathTest {

    /** All orderings of the old app (FoundFilesOrderByFilter); stored, never rename. */
    @Test
    fun searchOrdersAreStable() {
        assertEquals(
            listOf(
                "NAME_ASCENDING", "NAME_DESCENDING",
                "CREATION_TIME_OLDEST_FIRST", "CREATION_TIME_NEWEST_FIRST",
                "LAST_WRITE_TIME_OLDEST_FIRST", "LAST_WRITE_TIME_NEWEST_FIRST",
                "SIZE_SMALLEST_FIRST", "SIZE_LARGEST_FIRST",
            ),
            SearchOrder.entries.map { it.name },
        )
    }
}
