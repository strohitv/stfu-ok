package ink.stroh.stfuok.playlistservice.app.release

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS10 item 1 (DEC Q330 a): the build writes the runnable JAR under its release name (Q298). */
class ReleaseJarIT {
    @TempDir
    lateinit var folder: Path

    @Test
    fun theReleaseJarStartsAndRefusesToRunWithoutGoogleClientData() {
        val jar = Path.of("target", "release", "stfu-ok-playlistservice.jar")
        assertTrue(Files.isRegularFile(jar), "$jar is missing")
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val process = ProcessBuilder(java, "-jar", jar.toString(), "--stfuok.playlistservice.folder=$folder", "--stfuok.playlistservice.managed")
            .redirectErrorStream(true)
            .apply {
                environment().keys.removeAll { it.startsWith("STFUOK_GOOGLE_") || it.startsWith("STFUOK_PLAYLISTSERVICE_") }
            }
            .start()
        process.outputStream.close()
        val finished = process.waitFor(90, TimeUnit.SECONDS)
        if (!finished) process.destroyForcibly()
        val output = process.inputStream.bufferedReader().readText()

        assertTrue(finished, "the service did not end: $output")
        assertEquals(1, process.exitValue(), output)
        assertTrue("STFUOK_GOOGLE_CLIENT_ID" in output, output)
    }

    /** BUG2: every build replaces the release JAR, though both carry the fixed date of a reproducible build. */
    @Test
    fun theReleaseJarIsThisBuildsJar() {
        val release = Path.of("target", "release", "stfu-ok-playlistservice.jar")
        val exec = Files.list(Path.of("target")).use { files ->
            files.filter { it.fileName.toString().endsWith("-exec.jar") }.toList().single()
        }

        assertEquals(-1L, Files.mismatch(release, exec), "$release differs from $exec")
    }

    /** CS7a3 test 6 (P1): the service's runnable JAR holds neither the mock nor the service's testkit. */
    @Test
    fun theRunnableJarHoldsNoMockAndNoTestkit() {
        val exec = Files.list(Path.of("target")).use { files ->
            files.filter { it.fileName.toString().endsWith("-exec.jar") }.toList().single()
        }
        val libraries = java.util.zip.ZipFile(exec.toFile()).use { jar ->
            jar.entries().toList().map { it.name }.filter { it.startsWith("BOOT-INF/lib/") }
        }

        assertTrue(libraries.isNotEmpty(), "no libraries in $exec")
        assertEquals(emptyList(), libraries.filter { "stfu-ok-playlistservice-mock" in it || "stfu-ok-playlistservice-testkit" in it })
    }
}
