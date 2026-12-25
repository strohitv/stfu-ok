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
}
