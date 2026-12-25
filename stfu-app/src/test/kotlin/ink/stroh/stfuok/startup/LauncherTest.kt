package ink.stroh.stfuok.startup

import ink.stroh.stfuok.instance.SingleInstance
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

class LauncherTest {
    @TempDir
    lateinit var folder: Path


    @Test
    fun mainForwardsAllArgumentsUnchanged() {
        var received: List<String>? = null

        Launcher.launch(arrayOf("showreleasenotes", "--x=1", "showreleasenotes", "")) { received = it.toList() }

        assertEquals(listOf("showreleasenotes", "--x=1", "showreleasenotes", ""), received)
    }

    /** spec/05 "Network", DEC Q99: the proxy settings of the operating system apply, a -D setting wins. */
    @Test
    fun theProxySettingsOfTheSystemApplyUnlessTheJvmWasToldOtherwise() {
        val unset = Properties()
        val told = Properties().apply { setProperty("java.net.useSystemProxies", "false") }
        var seenAtStart: String? = null

        Launcher.launch(arrayOf(), unset) { seenAtStart = unset.getProperty("java.net.useSystemProxies") }
        Launcher.launch(arrayOf(), told) {}

        assertEquals("true", seenAtStart)
        assertEquals("false", told.getProperty("java.net.useSystemProxies"))
    }

    /**
     * DEC E1: the desktop app runs with a display (Spring Boot would set AWT headless), so the tray can be chosen;
     * a -D setting wins.
     */
    @Test
    fun theDesktopIsNotHeadlessUnlessTheJvmWasToldOtherwise() {
        val unset = Properties()
        val told = Properties().apply { setProperty("java.awt.headless", "true") }
        var seenAtStart: String? = null

        Launcher.launch(arrayOf(), unset) { seenAtStart = unset.getProperty("java.awt.headless") }
        Launcher.launch(arrayOf(), told) {}

        assertEquals("false", seenAtStart)
        assertEquals("true", told.getProperty("java.awt.headless"))
    }

    /** main(): the first start runs the app; a later one ends with exit code 0 without starting it. */
    @Test
    fun theLauncherStartsOnlyTheFirstInstance() {
        val started = mutableListOf<String>()
        val exits = mutableListOf<Int>()
        val claim = SingleInstance(folder).claim { }

        Launcher.launch(arrayOf(), java.util.Properties(), instance = { SingleInstance(folder).claim { } }, exit = { exits += it }) { started += "second" }
        claim?.close()
        Launcher.launch(arrayOf(), java.util.Properties(), instance = { SingleInstance(folder).claim { } }, exit = { exits += it }) { started += "third" }

        assertEquals(listOf("third"), started)
        assertEquals(listOf(0), exits)
    }
}
