package ink.stroh.stfuok.instance

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** DEC Q229, X2: one instance per data folder; the OS frees the lock when the holder ends. */
class InstanceLockTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun onlyOneHolderAtATimeAndFreeAgainWhenReleased() {
        val first = assertNotNull(InstanceLock(folder).tryAcquire())
        val second = InstanceLock(folder).tryAcquire()
        first.close()
        val third = InstanceLock(folder).tryAcquire()

        assertNull(second)
        assertNotNull(third).close()
        assertEquals(true, folder.resolve("instance.lock").toFile().exists())
    }
}
