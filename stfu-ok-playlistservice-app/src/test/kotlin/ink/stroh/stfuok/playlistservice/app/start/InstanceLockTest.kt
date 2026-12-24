package ink.stroh.stfuok.playlistservice.app.start

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** PS5 test 7 (P8, DEC Q274): one running service per instance folder. */
class InstanceLockTest {
    @TempDir
    lateinit var folder: Path

    @TempDir
    lateinit var other: Path

    @Test
    fun `a second claim on the same folder fails while the first holds it`() {
        assertNotNull(InstanceLock.claim(folder)).use {
            assertNull(InstanceLock.claim(folder))
        }
    }

    @Test
    fun `another folder can be claimed at the same time and a released folder again`() {
        assertNotNull(InstanceLock.claim(folder)).use {
            assertNotNull(InstanceLock.claim(other)).close()
        }
        assertNotNull(InstanceLock.claim(folder)).close()
    }
}
