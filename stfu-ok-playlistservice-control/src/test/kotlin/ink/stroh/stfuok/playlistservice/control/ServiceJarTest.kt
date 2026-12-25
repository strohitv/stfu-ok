package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q316 (a): the service JAR named in the settings, else the one next to the program's JAR. */
class ServiceJarTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun theSettingWinsElseTheJarNextToTheProgramIsUsed() {
        val own = Files.createFile(folder.resolve("stfu-ok-playlistservice-control.jar"))
        val beside = Files.createFile(folder.resolve("stfu-ok-playlistservice.jar"))
        val given = Files.createFile(folder.resolve("built-service.jar"))

        assertEquals(given, ServiceJar.find(given, own))
        assertEquals(beside, ServiceJar.find(null, own))
        assertEquals(beside, ServiceJar.find(folder.resolve("missing.jar"), own))
        Files.delete(beside)
        assertEquals(null, ServiceJar.find(null, own))
        assertEquals(null, ServiceJar.find(null, null))
    }

    /** Started with java -jar, the class path is the own JAR; inside a Spring Boot JAR the code source has no file name. */
    @Test
    fun theOwnJarIsTheClassPathOfAJavaJarStart(@TempDir folder: Path) {
        val own = Files.createFile(folder.resolve("stfu-ok-playlistservice-control.jar"))
        val nested = Path.of(folder.root.toString())

        assertEquals(own.toAbsolutePath(), ServiceJar.own(own.toString()) { nested })
        assertEquals(null, ServiceJar.own(folder.resolve("classes").toString()) { nested })
        assertEquals(own, ServiceJar.own(folder.resolve("classes").toString()) { own })
    }
}
