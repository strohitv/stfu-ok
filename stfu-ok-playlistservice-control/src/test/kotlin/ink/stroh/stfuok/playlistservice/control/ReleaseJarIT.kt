package ink.stroh.stfuok.playlistservice.control

import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS10 item 1 (DEC Q330 a): the build writes the runnable control program under its release name (Q298). */
class ReleaseJarIT {
    @Test
    fun theReleaseJarStartsTheControlProgram() {
        val jar = Path.of("target", "release", "stfu-ok-playlistservice-control.jar")
        assertTrue(Files.isRegularFile(jar), "$jar is missing")

        val start = JarFile(jar.toFile()).use { it.manifest.mainAttributes.getValue("Start-Class") }

        assertEquals(ControlApplication::class.java.name + "Kt", start)
    }

    /** BUG2: every build replaces the release JAR, though both carry the fixed date of a reproducible build. */
    @Test
    fun theReleaseJarIsThisBuildsJar() {
        val release = Path.of("target", "release", "stfu-ok-playlistservice-control.jar")
        val exec = Files.list(Path.of("target")).use { files ->
            files.filter { it.fileName.toString().endsWith("-exec.jar") }.toList().single()
        }

        assertEquals(-1L, Files.mismatch(release, exec), "$release differs from $exec")
    }
}
