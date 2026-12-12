package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.adapter.filesystem.watch.FsEventsMapping.Signal
import ink.stroh.stfuok.core.domain.FileChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * FSEvents flags as signals of the port (DEC F1); a pure function, so it runs on every OS. FSEvents reports real
 * paths (/private/var for /var), the listener gets them below the directory as the core gave it.
 */
class FsEventsMappingTest {
    private val existing = mutableSetOf<String>()
    private fun mapping(recursive: Boolean = true) = FsEventsMapping("/private/var/videos", "/var/videos", recursive) { it in existing }

    private val created = 0x100
    private val removed = 0x200
    private val renamed = 0x800
    private val modified = 0x1000
    private val isFile = 0x10000

    @Test
    fun aCreatedFileIsCreatedAtThePathTheCoreGave() {
        existing += "/private/var/videos/a.mp4"

        assertEquals(Signal.Changed(FileChange.Created("/var/videos/a.mp4")), mapping().map("/private/var/videos/a.mp4", created or isFile))
    }

    @Test
    fun aModifiedFileIsModified() {
        existing += "/private/var/videos/a.mp4"

        assertEquals(Signal.Changed(FileChange.Modified("/var/videos/a.mp4")), mapping().map("/private/var/videos/a.mp4", modified or isFile))
    }

    @Test
    fun aRemovedFileIsDeleted() {
        assertEquals(Signal.Changed(FileChange.Deleted("/var/videos/a.mp4")), mapping().map("/private/var/videos/a.mp4", removed or isFile))
    }

    /** FSEvents sends both ends of a rename with the same flag; the one that exists is the new name. */
    @Test
    fun aRenamedPathIsCreatedWhereItExistsAndDeletedWhereNot() {
        existing += "/private/var/videos/a.mp4"

        assertEquals(Signal.Changed(FileChange.Created("/var/videos/a.mp4")), mapping().map("/private/var/videos/a.mp4", renamed or isFile))
        assertEquals(Signal.Changed(FileChange.Deleted("/var/videos/a.part")), mapping().map("/private/var/videos/a.part", renamed or isFile))
    }

    /** Flags of several changes within the latency are merged; whether the path exists now decides. */
    @Test
    fun mergedFlagsAreDecidedByWhetherThePathExists() {
        assertEquals(Signal.Changed(FileChange.Deleted("/var/videos/a.mp4")), mapping().map("/private/var/videos/a.mp4", created or modified or removed or isFile))
        existing += "/private/var/videos/b.mp4"
        assertEquals(Signal.Changed(FileChange.Created("/var/videos/b.mp4")), mapping().map("/private/var/videos/b.mp4", created or modified or removed or isFile))
    }

    @Test
    fun mustScanSubDirsAndDroppedEventsAreAnOverflow() {
        listOf(0x1, 0x2, 0x4).forEach { assertEquals(Signal.Overflow, mapping().map("/private/var/videos", it), "flag $it") }
    }

    @Test
    fun aChangedRootIsUnavailable() {
        assertIs<Signal.Unavailable>(mapping().map("/private/var/videos", 0x20))
    }

    @Test
    fun anUnmountedVolumeAboveTheDirectoryIsUnavailable() {
        assertIs<Signal.Unavailable>(mapping().map("/private/var", 0x80))
        assertNull(mapping().map("/Volumes/other", 0x80))
    }

    @Test
    fun aDeepPathIsLeftOutWhenNotRecursive() {
        existing += "/private/var/videos/season1/e1.mp4"

        assertNull(mapping(recursive = false).map("/private/var/videos/season1/e1.mp4", created or isFile))
        assertEquals(
            Signal.Changed(FileChange.Created("/var/videos/season1/e1.mp4")),
            mapping(recursive = true).map("/private/var/videos/season1/e1.mp4", created or isFile),
        )
    }

    @Test
    fun pathsOutsideTheDirectoryAndFlagsWithoutAnItemChangeAreLeftOut() {
        existing += "/private/var/videos2/a.mp4"

        assertNull(mapping().map("/private/var/videos2/a.mp4", created or isFile))
        assertNull(mapping().map("/private/var/videos", 0x10)) // history done
    }
}
