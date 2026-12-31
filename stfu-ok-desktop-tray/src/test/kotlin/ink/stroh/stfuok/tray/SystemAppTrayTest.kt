package ink.stroh.stfuok.tray

import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q371 (a), BUG1a P6: which tray a program gets. */
class SystemAppTrayTest {
    private val calls = mutableListOf<String>()

    private inner class FakeTray(private val name: String, private val installs: Boolean) : AppTray {
        override fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean {
            calls += "$name.install"
            return installs
        }

        override fun refreshMenu() {
            calls += "$name.refreshMenu"
        }

        override fun remove() {
            calls += "$name.remove"
        }
    }

    private fun tray(linux: Boolean, statusNotifier: Boolean, awt: Boolean) =
        SystemAppTray(linux, FakeTray("sni", statusNotifier), FakeTray("awt", awt))

    @Test
    fun onLinuxWithAHostTheStatusNotifierItem() {
        val installed = tray(linux = true, statusNotifier = true, awt = true).install("stfu-ok", { emptyList() }, {})

        assertEquals(listOf<Any>(true, listOf("sni.install")), listOf(installed, calls))
    }

    @Test
    fun onLinuxWithoutAHostTheAwtTray() {
        val installed = tray(linux = true, statusNotifier = false, awt = true).install("stfu-ok", { emptyList() }, {})

        assertEquals(listOf<Any>(true, listOf("sni.install", "awt.install")), listOf(installed, calls))
    }

    @Test
    fun onWindowsAndMacOsTheAwtTrayOnly() {
        val installed = tray(linux = false, statusNotifier = true, awt = true).install("stfu-ok", { emptyList() }, {})

        assertEquals(listOf<Any>(true, listOf("awt.install")), listOf(installed, calls))
    }

    @Test
    fun theMenuAndTheRemovalGoToThePickedTray() {
        val tray = tray(linux = true, statusNotifier = false, awt = true)
        tray.install("stfu-ok", { emptyList() }, {})

        tray.refreshMenu()
        tray.remove()

        assertEquals(listOf("sni.install", "awt.install", "awt.refreshMenu", "awt.remove"), calls)
    }

    /** GNOME without its extension, or no display: no icon, so closing asks (KB4 P4). */
    @Test
    fun withoutAnyTrayInstallAnswersFalseAndTheRestDoesNothing() {
        val tray = tray(linux = true, statusNotifier = false, awt = false)

        val installed = tray.install("stfu-ok", { emptyList() }, {})
        tray.refreshMenu()
        tray.remove()

        assertEquals(listOf<Any>(false, listOf("sni.install", "awt.install")), listOf(installed, calls))
    }
}
