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
}
