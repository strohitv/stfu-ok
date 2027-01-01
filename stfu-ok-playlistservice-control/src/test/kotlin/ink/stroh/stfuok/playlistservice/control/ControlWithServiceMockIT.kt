package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.client.ClientResult
import javafx.application.Platform
import org.junit.jupiter.api.AfterAll
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.nio.file.Path
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.net.ServerSocket
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * CS7b test 4 (P4, DEC Q392 a): the playlist service mock started from its JAR as its own process (as in use), and the
 * control program set to it as "Der Playlistservice auf diesem Computer" (its folder): the program shows it running, and through the program's own client the test channel has its three
 * playlists and a task "Sofort" ends done. The window's parts are checked by the window's own tests.
 */
@SpringBootTest(
    classes = [ControlApplication::class],
    properties = ["stfuok.control.ui.enabled=false"],
)
class ControlWithServiceMockIT {
    @Autowired
    lateinit var model: ControlModel

    @Autowired
    lateinit var targets: () -> ServiceTarget

    @Autowired
    lateinit var clients: ClientFactory

    private fun <T> value(result: ClientResult<T>): T = assertIs<ClientResult.Success<T>>(result, "$result").value

    private fun waitUntil(seconds: Long, condition: () -> Boolean): Boolean {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds)
        while (!condition() && System.nanoTime() < deadline) Thread.onSpinWait()
        return condition()
    }

    @Test
    fun theControlProgramShowsTheMockRunningAndItsTestChannelWorks() {
        runCatching { Platform.startup {} }
        Platform.setImplicitExit(false)

        model.refresh()
        val running = waitUntil(15) { model.state.get().let { "läuft" in it || "running" in it } }
        val client = clients(targets().connection().getOrThrow())
        // The access key is in the folder before the server listens; it answers a moment later.
        val answers = waitUntil(30) { client.version() is ClientResult.Success }
        val channel = value(client.channels()).single()
        val playlists = value(client.playlists(channel.id)).map { it.title }
        value(client.createTask(TaskCreateJson(channel.id, "abcdefghijk", "PL-stfu-ok-mock-1")))
        val done = waitUntil(15) { value(client.tasks()).map { it.state } == listOf("DONE") }

        assertTrue(answers, "the mock service does not answer")
        assertTrue(running, model.state.get())
        assertEquals("stfu-ok Testkanal (Mock)", channel.title)
        assertEquals(listOf("Testplaylist 1", "Testplaylist 2", "Testplaylist 3"), playlists)
        assertTrue(done, "${value(client.tasks()).map { it.state }}")
    }

    companion object {
        private val controlFolder = Files.createTempDirectory("cs7b-control")
        private val serviceFolder = Files.createTempDirectory("cs7b-service")
        private var service: Process? = null
        private val mockJar = Path.of("..", "stfu-ok-playlistservice-mock", "target", "release", "stfu-ok-playlistservice-mock.jar")

        @JvmStatic
        @DynamicPropertySource
        fun folders(registry: DynamicPropertyRegistry) {
            check(Files.isRegularFile(mockJar)) { "$mockJar is missing: build stfu-ok-playlistservice-mock first" }
            // The port in the service's settings file, where both the service and the control program read it.
            val port = ServerSocket(0).use { it.localPort }
            Files.writeString(serviceFolder.resolve("playlistservice.properties"), "${LocalService.PORT_KEY}=$port\n")
            val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
            service = ProcessBuilder(java, "-jar", mockJar.toAbsolutePath().toString(), "--stfuok.playlistservice.folder=$serviceFolder").redirectErrorStream(true).redirectOutput(serviceFolder.resolve("mock-output.txt").toFile()).start()
            // Ready once the service wrote its access key into its folder.
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(60)
            while (!Files.isRegularFile(serviceFolder.resolve("access-key")) && System.nanoTime() < deadline) Thread.onSpinWait()
            val jar = mockJar.toAbsolutePath()
            ControlSettingsFile(controlFolder).save(ControlSettings(serviceFolder = serviceFolder, serviceJar = jar))
            registry.add("stfuok.control.folder") { controlFolder.toString() }
        }

        @JvmStatic
        @AfterAll
        fun stop() {
            service?.destroy()
            service?.waitFor(20, TimeUnit.SECONDS)
        }
    }
}
