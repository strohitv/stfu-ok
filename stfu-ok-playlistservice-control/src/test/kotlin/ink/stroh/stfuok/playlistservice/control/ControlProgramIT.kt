package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import javafx.application.Platform
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals

/** PS7c item 39: the started program, on temporary folders, shows the running service on this computer. */
@SpringBootTest(classes = [ControlApplication::class], properties = ["stfuok.control.ui.enabled=false"])
@Import(ControlProgramIT.TestService::class)
class ControlProgramIT {
    @Autowired
    lateinit var model: ControlModel

    @TestConfiguration(proxyBeanMethods = false)
    class TestService {
        @Bean
        @Primary
        fun testClients(): ClientFactory = ClientFactory { service.withKey(it.accessKey) }

        /** PS9 item 39: the Windows setup with a runner that records, so nothing on this computer changes. */
        @Bean
        @Primary
        fun testSetups(): ServiceSetups = ServiceSetups {
            ink.stroh.stfuok.playlistservice.setup.ServiceSetup.of("Windows 11", controlFolder, emptyMap(), "tester", null) { command, _ ->
                synchronized(commands) { commands += command.joinToString(" ") }
                ink.stroh.stfuok.playlistservice.setup.CommandResult(if (command[1] == "/Query") 1 else 0, "")
            }
        }
    }

    @Test
    fun theStartedProgramShowsTheRunningServiceOnThisComputer() {
        runCatching { Platform.startup {} }
        Platform.setImplicitExit(false)

        model.refresh()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (model.state.get() != "läuft (Version 0.0.1-fake)" && model.state.get() != "running (version 0.0.1-fake)" && System.nanoTime() < deadline) Thread.onSpinWait()

        assertEquals(true, model.state.get().contains("0.0.1-fake"), model.state.get())
        assertEquals(true, model.localActions.get())
    }

    /** PS9 item 39: the setup actions work in the full control-program context, against a fake runner. */
    @Test
    fun theServiceOnThisComputerIsSetUpThroughTheServiceMenusAction() {
        runCatching { Platform.startup {} }
        Platform.setImplicitExit(false)

        model.refresh()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        fun offered() = java.util.concurrent.CompletableFuture<List<ControlModel.SetupAction>>()
            .also { done -> Platform.runLater { done.complete(model.setupActions.toList()) } }.get(10, TimeUnit.SECONDS)
        while (offered().size < 2 && System.nanoTime() < deadline) Thread.onSpinWait()
        val offered = offered()
        model.runSetup(ControlModel.SetupAction.SET_UP_USER)
        while (synchronized(commands) { commands.none { it.startsWith("schtasks /Run") } } && System.nanoTime() < deadline) Thread.onSpinWait()

        assertEquals(listOf(ControlModel.SetupAction.SET_UP_USER, ControlModel.SetupAction.SET_UP_SYSTEM), offered)
        val created = synchronized(commands) { commands.filterNot { "/Query" in it } }
        assertEquals(listOf("schtasks /Create", "schtasks /Run"), created.map { it.split(" ").take(2).joinToString(" ") }, created.toString())
    }

    companion object {
        val commands = mutableListOf<String>()
        val service = FakePlaylistServiceClient()
        private val controlFolder = Files.createTempDirectory("ps7c-control")
        private val serviceFolder = Files.createTempDirectory("ps7c-service").also { Files.writeString(it.resolve("access-key"), service.accessKey) }

        @JvmStatic
        @DynamicPropertySource
        fun folders(registry: DynamicPropertyRegistry) {
            val jar = Files.writeString(controlFolder.resolve("stfu-ok-playlistservice.jar"), "")
            ControlSettingsFile(controlFolder).save(ControlSettings(serviceFolder = serviceFolder, serviceJar = jar))
            registry.add("stfuok.control.folder") { controlFolder.toString() }
        }
    }
}
