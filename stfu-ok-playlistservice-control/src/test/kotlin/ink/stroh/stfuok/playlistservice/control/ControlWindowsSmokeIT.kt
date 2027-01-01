package ink.stroh.stfuok.playlistservice.control

import javafx.scene.Node
import javafx.scene.Parent
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * CS7b test 6 (P3, DEC Q393 c): on real Windows, the control program's window (C1) and its settings (C2) reach UI
 * Automation with their titles, and the control with the focus has a name. Runs in its own failsafe run with real
 * windows: the Windows CI step "windows smoke".
 */
@EnabledOnOs(OS.WINDOWS)
@SpringBootTest(classes = [ControlApplication::class], properties = ["stfuok.control.ui.enabled=true"])
class ControlWindowsSmokeIT {
    @Autowired
    lateinit var texts: ControlTexts

    private fun <T : Any> waitFor(what: String, find: () -> T?): T {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
        while (System.nanoTime() < deadline) {
            FxThread.run(find)?.let { return it }
            Thread.onSpinWait()
        }
        error("no $what within 20 s")
    }

    private fun shown(title: String): Stage =
        waitFor("window \"$title\"") { Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing && it.title == title } }

    private fun nodes(node: Node): List<Node> = listOf(node) + ((node as? Parent)?.childrenUnmodifiable?.flatMap(::nodes) ?: emptyList())

    /** What UI Automation gets for the window in front; waits for [expected]. */
    private fun focused(expected: String): Map<String, String> {
        val script = Path.of(javaClass.getResource("/uia/focused-window.ps1")!!.toURI()).toString()
        val process = ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-File", script, "-Expected", expected)
            .redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor(30, TimeUnit.SECONDS)) { "PowerShell did not end: $output" }
        return output.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=').trim() }
    }

    private fun gap(stage: Stage): String? {
        FxThread.run {
            stage.toFront()
            stage.requestFocus()
        }
        val seen = focused(stage.title)
        println("CS7b smoke ${stage.title}: $seen")
        return when {
            seen["window"] != stage.title -> "${stage.title}: the window in front is \"${seen["window"]}\""
            seen["focused"].isNullOrBlank() -> "${stage.title}: the focused control (${seen["type"]}) has no name"
            else -> null
        }
    }

    @Test
    fun theWindowAndItsSettingsReachUiAutomationWithTheirTitles() {
        val main = shown(texts.text("window.title"))
        val mainGap = gap(main)
        val view = FxThread.run { nodes(main.scene.root).filterIsInstance<ControlView>().single() }
        FxThread.run { view.openSettings() }
        val settings = shown(texts.text("settings.title"))
        val settingsGap = gap(settings)
        FxThread.run { settings.hide() }

        assertEquals(emptyList(), listOfNotNull(mainGap, settingsGap))
    }

    companion object {
        private val controlFolder = Files.createTempDirectory("cs7b-smoke-control")
        private val serviceFolder = Files.createTempDirectory("cs7b-smoke-service")

        @JvmStatic
        @DynamicPropertySource
        fun folders(registry: DynamicPropertyRegistry) {
            val jar = Files.writeString(controlFolder.resolve("stfu-ok-playlistservice.jar"), "")
            ControlSettingsFile(controlFolder).save(ControlSettings(serviceFolder = serviceFolder, serviceJar = jar))
            registry.add("stfuok.control.folder") { controlFolder.toString() }
        }
    }
}
