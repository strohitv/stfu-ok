package ink.stroh.stfuok.playlistservice.app.start

import ink.stroh.stfuok.playlistservice.setup.ServiceCommand
import ink.stroh.stfuok.playlistservice.setup.ServiceSetup
import ink.stroh.stfuok.playlistservice.setup.SetupKind
import ink.stroh.stfuok.playlistservice.setup.SetupQuestion
import ink.stroh.stfuok.playlistservice.setup.SetupState
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS9 items 14, 17, 18: the service asks before it starts, with the setting of its folder, and stores "nicht mehr fragen". */
class ServiceSetupAtStartTest {
    @TempDir
    lateinit var folder: Path

    private val written = mutableListOf<String>()
    private val setup = object : ServiceSetup {
        override fun state() = SetupState(SetupKind.NONE)
        override fun setUpUser(command: ServiceCommand) = Result.success(Unit)
        override fun removeUser() = Result.success(Unit)
        override fun start() = Result.success(Unit)
        override fun stop() = Result.success(Unit)
    }

    private fun start(args: List<String>, vararg answers: String) = ServiceSetupAtStart.run(
        args = args, env = emptyMap(), terminal = true, folder = folder, setup = setup, jar = "/opt/s.jar", java = "/jdk/bin/java",
        locale = Locale.GERMAN, read = ArrayDeque(answers.toList())::removeFirstOrNull, write = { written += it },
    )

    @Test
    fun dontAskAgainIsWrittenIntoTheSettingsFileAndThenHolds() {
        val first = start(emptyList(), "m")
        val second = start(emptyList())

        assertEquals(SetupQuestion.Outcome.CONTINUE to SetupQuestion.Outcome.CONTINUE, first to second)
        assertEquals(1, written.size)
        assertEquals(true, "stfuok.playlistservice.setup-question=never" in Files.readString(folder.resolve("playlistservice.properties")))
    }

    @Test
    fun theSettingOfAStartArgumentWinsAndWithoutAJarNothingIsAsked() {
        start(listOf("--stfuok.playlistservice.setup-question=never"))
        val withoutJar = ServiceSetupAtStart.run(emptyList(), emptyMap(), true, folder, setup, null, "/jdk/bin/java", Locale.GERMAN, { "b" }) { written += it }

        assertEquals(emptyList(), written)
        assertEquals(SetupQuestion.Outcome.CONTINUE, withoutJar)
    }

    /** Started with java -jar, the class path is the JAR; the code source inside a Spring Boot JAR has no file name. */
    @Test
    fun theRunningJarIsTheClassPathOfAJavaJarStart(@TempDir folder: Path) {
        val jar = Files.writeString(folder.resolve("stfu-ok-playlistservice.jar"), "")
        val nested = Path.of(folder.root.toString())

        assertEquals(jar.toAbsolutePath().toString(), ServiceSetupAtStart.runningJar(jar.toString()) { nested })
        assertEquals(null, ServiceSetupAtStart.runningJar(folder.resolve("classes").toString()) { nested })
        assertEquals(jar.toString(), ServiceSetupAtStart.runningJar(folder.resolve("classes").toString()) { jar })
    }
}
