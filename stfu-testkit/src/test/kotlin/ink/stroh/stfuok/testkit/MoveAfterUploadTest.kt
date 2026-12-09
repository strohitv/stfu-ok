package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.MoveAfterUpload
import ink.stroh.stfuok.core.domain.PathRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MoveAfterUploadTest {

    private val fs = InMemoryFileSystem()
    private val log = RecordingLogger()
    private val mover = MoveAfterUpload(fs, PathRules.LINUX, log)

    /** analysis/05 2.5 step 4: the file is moved and the new path is returned for the entry. */
    @Test
    fun theVideoIsMovedIntoTheTargetDirectory() {
        fs.directory("/videos")
        fs.directory("/done")
        fs.file("/videos/clip.mp4")

        val moved = mover.move("/videos/clip.mp4", "/done")

        assertEquals("/done/clip.mp4", moved)
        assertNull(fs.stat("/videos/clip.mp4"))
    }

    /** analysis/05 2.5 step 3: " (2)", " (3)", ... before the extension while the name is taken. */
    @Test
    fun aTakenNameGetsTheNextFreeNumber() {
        fs.directory("/videos")
        fs.directory("/done")
        fs.file("/videos/clip.mp4")
        fs.file("/done/clip.mp4")
        fs.file("/done/clip (2).mp4")

        assertEquals("/done/clip (3).mp4", mover.move("/videos/clip.mp4", "/done"))
    }

    /** analysis/05 2.5 step 1: a video that is gone is skipped; the entry keeps its path, nothing is created. */
    @Test
    fun aVideoThatIsGoneIsSkipped() {
        fs.directory("/videos")

        assertEquals("/videos/clip.mp4", mover.move("/videos/clip.mp4", "/done"))
        assertNull(fs.stat("/done"))
        assertEquals(emptyList(), log.entries)
    }

    /** analysis/05 2.5 step 2: a missing target directory is created first. */
    @Test
    fun aMissingTargetDirectoryIsCreated() {
        fs.directory("/videos")
        fs.file("/videos/clip.mp4")

        assertEquals("/done/2026/clip.mp4", mover.move("/videos/clip.mp4", "/done/2026"))
        assertEquals(true, fs.stat("/done/2026/clip.mp4") != null)
    }

    /** DEC Q46: a failing move is logged at WARNING with the paths; the entry keeps its path. */
    @Test
    fun aFailingMoveIsLoggedAndTheVideoKeepsItsPath() {
        fs.directory("/videos")
        fs.directory("/done")
        fs.file("/videos/clip.mp4")
        fs.failingMoves = "disk full"

        assertEquals("/videos/clip.mp4", mover.move("/videos/clip.mp4", "/done"))
        assertEquals(listOf("WARNING Move after upload of /videos/clip.mp4 to /done failed: disk full"), log.entries)
    }

    /** DEC Q46: a target directory that cannot be created is logged; the video stays. */
    @Test
    fun aTargetDirectoryThatCannotBeCreatedIsLoggedAndTheVideoStays() {
        fs.directory("/videos")
        fs.file("/videos/clip.mp4")
        fs.failingDirectoryCreation = "no permission"

        assertEquals("/videos/clip.mp4", mover.move("/videos/clip.mp4", "/done"))
        assertEquals(listOf("WARNING Move after upload of /videos/clip.mp4 to /done failed: no permission"), log.entries)
        assertEquals(true, fs.stat("/videos/clip.mp4") != null)
    }

    /** analysis/05 2.5 (.NET GetExtension): a name that starts with a dot is all extension, so the number comes first. */
    @Test
    fun aNameStartingWithADotGetsTheNumberBeforeIt() {
        fs.directory("/videos")
        fs.directory("/done")
        fs.file("/videos/.clip")
        fs.file("/done/.clip")

        assertEquals("/done/ (2).clip", mover.move("/videos/.clip", "/done"))
    }
}
