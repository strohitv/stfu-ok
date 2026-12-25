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
        val process = ProcessBuilder(java, "-jar", jar.toString(), "--stfu.playlistservice.folder=$folder", "--stfu.playlistservice.managed")
            .redirectErrorStream(true)
            .apply {
                environment().keys.removeAll { it.startsWith("STFU_GOOGLE_") || it.startsWith("STFU_PLAYLISTSERVICE_") }
            }
            .start()
        process.outputStream.close()
        val finished = process.waitFor(90, TimeUnit.SECONDS)
        if (!finished) process.destroyForcibly()
        val output = process.inputStream.bufferedReader().readText()

        assertTrue(finished, "the service did not end: $output")
        assertEquals(1, process.exitValue(), output)
        assertTrue("STFU_GOOGLE_CLIENT_ID" in output, output)
    }
}
