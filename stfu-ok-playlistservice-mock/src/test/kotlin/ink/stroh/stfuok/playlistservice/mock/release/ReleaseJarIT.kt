package ink.stroh.stfuok.playlistservice.mock.release

import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** CS7a3 test 5 (P1): `mvn package` builds the service mock's runnable JAR under its name. */
class ReleaseJarIT {
    private val exec = Path.of("target").let { target ->
        Files.list(target).use { files -> files.toList().singleOrNull { it.fileName.toString().endsWith("-exec.jar") } }
    }
    private val release = Path.of("target", "release", "stfu-ok-playlistservice-mock.jar")

    @Test
    fun theMockJarIsTheRunnableJarAndStartsTheServiceMock() {
        assertTrue(exec != null, "no runnable JAR in target")
        assertTrue(Files.isRegularFile(release), "$release is missing")
        assertContentEquals(Files.readAllBytes(exec), Files.readAllBytes(release))
        val mainClass = ZipFile(release.toFile()).use { jar ->
            jar.getInputStream(jar.getEntry("META-INF/MANIFEST.MF")).bufferedReader().readLines()
                .first { it.startsWith("Start-Class:") }.substringAfter(':').trim()
        }
        assertEquals("ink.stroh.stfuok.playlistservice.mock.PlaylistServiceMockKt", mainClass)
    }
}
