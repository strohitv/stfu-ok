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
@SpringBootTest(classes = [ControlApplication::class], properties = ["stfu.control.ui.enabled=false"])
@Import(ControlProgramIT.TestService::class)
class ControlProgramIT {
    @Autowired
    lateinit var model: ControlModel

    @TestConfiguration(proxyBeanMethods = false)
    class TestService {
        @Bean
        @Primary
        fun testClients(): ClientFactory = ClientFactory { service.withKey(it.accessKey) }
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

    companion object {
        val service = FakePlaylistServiceClient()
        private val controlFolder = Files.createTempDirectory("ps7c-control")
        private val serviceFolder = Files.createTempDirectory("ps7c-service").also { Files.writeString(it.resolve("access-key"), service.accessKey) }

        @JvmStatic
        @DynamicPropertySource
        fun folders(registry: DynamicPropertyRegistry) {
            ControlSettingsFile(controlFolder).save(ControlSettings(serviceFolder = serviceFolder))
            registry.add("stfu.control.folder") { controlFolder.toString() }
        }
    }
}
