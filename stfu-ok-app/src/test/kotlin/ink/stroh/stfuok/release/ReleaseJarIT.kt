package ink.stroh.stfuok.release

import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * CS7a1 P2, P4: stfu-ok-app's runnable JAR has the classifier "exec" (so stfu-ok-mock can depend on the plain JAR), the
 * build copies it under its release name, and it holds nothing of the mock.
 */
class ReleaseJarIT {
    private val exec = Files.list(Path.of("target")).use { files -> files.toList().single { it.fileName.toString().endsWith("-exec.jar") } }
    private val release = Path.of("target", "release", "stfu-ok.jar")

    /** CS7a1 test 2: as BUG2 for the playlist service, every build replaces the copy. */
    @Test
    fun theReleaseJarIsTheRunnableJar() {
        assertTrue(Files.isRegularFile(release), "$release is missing")
        assertContentEquals(Files.readAllBytes(exec), Files.readAllBytes(release))
    }

    /** CS7a1 test 3: neither the testkit nor the mock is in the JAR of a release. */
    @Test
    fun theRunnableJarHoldsNoTestkitAndNoMock() {
        val libraries = ZipFile(exec.toFile()).use { jar -> jar.entries().toList().map { it.name }.filter { it.startsWith("BOOT-INF/lib/") } }

        assertTrue(libraries.isNotEmpty(), "no libraries in $exec")
        assertEquals(emptyList(), libraries.filter { "stfu-ok-testkit" in it || "stfu-ok-mock" in it })
    }
}
