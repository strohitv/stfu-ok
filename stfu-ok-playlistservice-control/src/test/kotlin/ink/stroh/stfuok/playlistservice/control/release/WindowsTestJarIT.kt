package ink.stroh.stfuok.playlistservice.control.release

import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * CS7a2 (DEC Q390 a): the Windows test JAR, built on Linux by scripts/windows-test-jars.sh (profile windows-test),
 * holds JavaFX for Windows and nothing of it for Linux or macOS. Runs only in that build; looks into the JAR without
 * starting it.
 */
class WindowsTestJarIT {
    // The module's folder: the script runs the tests inside Maven's JVM, whose working folder is the project's.
    private val jar = Path.of(System.getProperty("basedir") ?: ".", "target", "release", "stfu-ok-playlistservice-control-windows-test.jar")

    @Test
    fun theJarHoldsJavaFxForWindowsOnly() {
        assertTrue(Files.isRegularFile(jar), "$jar is missing")
        val (libraries, startClass) = ZipFile(jar.toFile()).use { zip ->
            zip.entries().toList().map { it.name }.filter { it.startsWith("BOOT-INF/lib/javafx-") }.map { it.substringAfterLast('/') } to
                zip.getInputStream(zip.getEntry("META-INF/MANIFEST.MF")).bufferedReader().readLines()
                    .first { it.startsWith("Start-Class:") }.substringAfter(':').trim()
        }

        assertTrue(listOf("base", "graphics", "controls", "fxml").all { part -> libraries.any { it.startsWith("javafx-$part-") && it.endsWith("-win.jar") } }, "$libraries")
        assertEquals(emptyList(), libraries.filter { it.endsWith("-linux.jar") || it.endsWith("-mac.jar") || it.contains("-mac-") || it.contains("-linux-") })
        // Maven 3.9 (CI) writes the Kotlin file class, Maven 3.10 (the owner's) the application class; Spring Boot's
        // launcher starts ControlApplicationKt.main from either (seen 2026-12-30).
        assertTrue(startClass in setOf(CONTROL, "${CONTROL}Kt"), startClass)
    }

    private companion object {
        const val CONTROL = "ink.stroh.stfuok.playlistservice.control.ControlApplication"
    }
}
