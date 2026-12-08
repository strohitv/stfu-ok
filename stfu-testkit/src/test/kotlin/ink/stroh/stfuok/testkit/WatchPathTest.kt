package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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

    @Test
    fun switchingRecursiveOffAlsoSwitchesSearchHiddenOff() {
        val path = WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", TemplateId(1)).copy(recursive = true, includeHidden = true)

        val changed = path.withRecursive(false)

        assertEquals(path.copy(recursive = false, includeHidden = false), changed)
    }

    @Test
    fun switchingSearchHiddenOnAlsoSwitchesRecursiveOn() {
        val path = WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", TemplateId(1))

        val changed = path.withIncludeHidden(true)

        assertEquals(path.copy(recursive = true, includeHidden = true), changed)
    }

    @Test
    fun aNewDirectoryHasTheDefaultsOfTheOldApp() {
        val path = WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", TemplateId(1))

        assertEquals("*.mp4;*.mkv", path.filterPatterns)
        assertEquals(SearchOrder.NAME_ASCENDING, path.searchOrder)
        assertEquals(listOf(false, false, false, false), listOf(path.recursive, path.includeHidden, path.inactive, path.moveAfterUpload))
        assertNull(path.moveTarget)
    }
}
