package ink.stroh.stfuok.tray

import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.bin.EmbeddedDBusDaemon
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.connections.transports.TransportBuilder
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import org.freedesktop.dbus.interfaces.DBus
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DEC Q371 (a), BUG1a: the tray icon as a StatusNotifierItem on a real bus: a private embedded daemon with a fake
 * watcher and a host that reads the item as Plasma's panel does, so nothing reaches the desktop that runs the tests.
 * Linux only, as the StatusNotifierItem itself (SystemAppTray) and the other D-Bus tests in CI: on the Windows runner
 * the embedded daemon's Unix socket dropped connections.
 */
@EnabledOnOs(OS.LINUX)
class SniAppTrayIT {
    private val listenAddress = TransportBuilder.createDynamicSession("UNIX", true)
    private val address = listenAddress.replace(",listen=true", "")
    private val daemon = EmbeddedDBusDaemon(listenAddress).also { it.startInBackgroundAndWait(10_000) }
    private val watcher = FakeWatcher(address)
    private val host = DBusConnectionBuilder.forAddress(address).withShared(false).build()
    private val tray = SniAppTray("stfu-ok", address)

    @AfterEach
    fun close() {
        tray.remove()
        host.close()
        watcher.close()
        daemon.close()
    }

    /** The item as the host sees it, at the bus name it registered with. */
    private fun item(name: String) = host.getRemoteObject(name, "/StatusNotifierItem", Properties::class.java)

    @Test
    fun installRegistersTheItemAtTheWatcherWithItsNameAndProperties() {
        assertTrue(tray.install("stfu-ok", { emptyList() }, {}))
        val name = watcher.nextRegistration()

        assertTrue(Regex("org\\.kde\\.StatusNotifierItem-${ProcessHandle.current().pid()}-\\d+").matches(name.orEmpty()), name)
        assertEquals(
            listOf<Any?>("ApplicationStatus", "stfu-ok", "stfu-ok", "Active", false),
            listOf("Category", "Id", "Title", "Status", "ItemIsMenu").map { item(name!!).Get<Any?>(ITEM, it) },
        )
    }

    /** The icon of AwtTray.icon() (red, opaque at its corner) in the sizes a panel picks from, ARGB in network order. */
    @Test
    fun theIconComesInFiveSizesAsArgbInNetworkByteOrder() {
        tray.install("stfu-ok", { emptyList() }, {})
        val name = watcher.nextRegistration()!!

        @Suppress("UNCHECKED_CAST")
        val pixmaps = (item(name).Get<Any?>(ITEM, "IconPixmap") as List<Array<Any?>>).map { (width, height, data) ->
            val bytes = (data as List<Byte>) // dbus-java hands a byte array inside a struct of a variant over as a list
            listOf(width, height, bytes.size, bytes.take(4).map { it.toInt() and 0xFF })
        }

        val corner = listOf(0xFF, 0xB0, 0x20, 0x20)
        assertEquals(listOf(16, 22, 24, 32, 48).map { listOf(it, it, it * it * 4, corner) }, pixmaps)
    }

    /** The tooltip of install is the item's title and its tooltip (no icon of its own, no description). */
    @Test
    fun theTooltipIsTheTitleAndTheToolTip() {
        tray.install("stfu-ok läuft", { emptyList() }, {})
        val name = watcher.nextRegistration()!!

        val toolTip = (item(name).Get<Any?>(ITEM, "ToolTip") as Array<*>).toList()

        assertEquals(listOf<Any?>("stfu-ok läuft", listOf("", emptyList<Any>(), "stfu-ok läuft", "")), listOf(item(name).Get<Any?>(ITEM, "Title"), toolTip))
    }

    /** A host may read every property at once (Plasma does). */
    @Test
    fun getAllGivesEveryPropertyAsGetDoes() {
        tray.install("stfu-ok", { emptyList() }, {})
        val name = watcher.nextRegistration()!!

        val all = item(name).GetAll(ITEM)

        val names = listOf("Category", "Id", "Title", "Status", "ItemIsMenu", "IconName", "IconPixmap", "ToolTip", "Menu")
        assertEquals(names.sorted(), all.keys.sorted())
        assertEquals(listOf<Any?>("ApplicationStatus", "stfu-ok", "stfu-ok", "Active", false, ""), names.take(6).map { all.getValue(it).value })
        assertEquals(5, (all.getValue("IconPixmap").value as List<*>).size)
    }

    @Test
    fun aLeftClickOpensTheWindowOnce() {
        val opened = AtomicInteger()
        tray.install("stfu-ok", { emptyList() }, { opened.incrementAndGet() })
        val name = watcher.nextRegistration()!!

        host.getRemoteObject(name, "/StatusNotifierItem", StatusNotifierItemBus::class.java).Activate(100, 200)

        assertEquals(1, opened.get())
    }

    /** Middle click, right click (no menu before BUG1b) and scrolling do nothing, and the host gets no error. */
    @Test
    fun theOtherClicksAndScrollingDoNothing() {
        val opened = AtomicInteger()
        tray.install("stfu-ok", { emptyList() }, { opened.incrementAndGet() })
        val item = host.getRemoteObject(watcher.nextRegistration()!!, "/StatusNotifierItem", StatusNotifierItemBus::class.java)

        item.SecondaryActivate(100, 200)
        item.ContextMenu(100, 200)
        item.Scroll(120, "vertical")

        assertEquals(0, opened.get())
    }

    /**
     * "Kein Tray-Symbol sichtbar" switched on and off again: the item goes from the bus and comes back. (The embedded
     * daemon announces a name that is taken, not one that is given up, so the test asks the bus.)
     */
    @Test
    fun removeGivesUpTheNameAndInstallRegistersAgain() {
        val bus = host.getRemoteObject("org.freedesktop.DBus", "/org/freedesktop/DBus", DBus::class.java)
        tray.install("stfu-ok", { emptyList() }, {})
        val first = watcher.nextRegistration()!!

        tray.remove()
        val ownedAfterRemove = bus.NameHasOwner(first)
        val installedAgain = tray.install("stfu-ok", { emptyList() }, {})
        val second = watcher.nextRegistration()!!

        assertEquals(listOf(false, true, true), listOf(ownedAfterRemove, installedAgain, bus.NameHasOwner(second)))
    }

    /** Plasma's panel restarts: the watcher leaves the bus and a new one takes its name. */
    @Test
    fun theItemRegistersAgainAtANewWatcher() {
        tray.install("stfu-ok", { emptyList() }, {})
        val name = watcher.nextRegistration()

        watcher.close()
        val registeredAgain = FakeWatcher(address).use { it.nextRegistration() }

        assertEquals(name, registeredAgain)
    }

    /** The names of tray items on the bus. */
    private fun itemsOnTheBus() = host.getRemoteObject("org.freedesktop.DBus", "/org/freedesktop/DBus", DBus::class.java)
        .ListNames().filter { it.startsWith("org.kde.StatusNotifierItem") }

    /** A watcher without a host (no panel shows the items): no icon would be seen, so the closing must ask. */
    @Test
    fun installAnswersFalseWhenNoHostIsRegistered() {
        watcher.close()
        FakeWatcher(address, hostRegistered = false).use {
            assertEquals(listOf<Any>(false, emptyList<String>()), listOf(tray.install("stfu-ok", { emptyList() }, {}), itemsOnTheBus()))
        }
    }

    @Test
    fun installAnswersFalseWithoutAWatcher() {
        watcher.close()

        assertEquals(listOf<Any>(false, emptyList<String>()), listOf(tray.install("stfu-ok", { emptyList() }, {}), itemsOnTheBus()))
    }

    @Test
    fun installAnswersFalseWithoutASessionBus(@TempDir folder: Path) {
        val nowhere = SniAppTray("stfu-ok", "unix:path=${folder.resolve("no-bus")}")

        assertEquals(false, nowhere.install("stfu-ok", { emptyList() }, {}))
    }

    /** BUG1b: the item names its menu, which Plasma shows on a right click. */
    @Test
    fun theItemNamesItsMenu() {
        tray.install("stfu-ok", { emptyList() }, {})
        val name = watcher.nextRegistration()!!

        val menu = item(name).Get<Any?>(ITEM, "Menu")

        assertEquals(listOf("/MenuBar", "/MenuBar"), listOf((menu as DBusPath).path, (item(name).GetAll(ITEM).getValue("Menu").value as DBusPath).path))
    }

    /** The menu as the host sees it. */
    private fun menu(name: String) = host.getRemoteObject(name, "/MenuBar", DBusMenuBus::class.java)

    /** An item of a layout as id, its properties (values only) and its children, whatever form dbus-java gives them. */
    private fun describe(item: Any?): List<Any?> {
        val parts = when (item) {
            is MenuLayout -> listOf(item.id, item.properties, item.children)
            is Array<*> -> item.toList()
            else -> error("not a layout item: $item")
        }
        @Suppress("UNCHECKED_CAST")
        val properties = (parts[1] as Map<String, Variant<*>>).mapValues { it.value.value }.toSortedMap()
        val children = (parts[2] as List<*>).map { describe((it as? Variant<*>)?.value ?: it) }
        return listOf(parts[0], properties, children)
    }

    @Test
    fun theLayoutHasOneItemPerEntryInOrder() {
        val entries = listOf(TrayEntry("Fenster anzeigen", true) {}, TrayEntry("Alles_starten", false) {})
        tray.install("stfu-ok", { entries }, {})
        val name = watcher.nextRegistration()!!

        val layout = describe(menu(name).GetLayout(0, -1, emptyList()).layout)

        val item = { id: Int, label: String, enabled: Boolean -> listOf(id, sortedMapOf<String, Any?>("enabled" to enabled, "label" to label, "visible" to true), emptyList<Any?>()) }
        assertEquals(listOf(0, sortedMapOf<String, Any?>("children-display" to "submenu"), listOf(item(1, "Fenster anzeigen", true), item(2, "Alles__starten", false))), layout)
    }

    private val chosen = java.util.concurrent.CopyOnWriteArrayList<String>()
    private val twoEntries = listOf(TrayEntry("Fenster anzeigen", true) { chosen += "open" }, TrayEntry("Beenden", true) { chosen += "quit" })

    @Test
    fun aClickOnAnEntryRunsItsAction() {
        tray.install("stfu-ok", { twoEntries }, {})
        val menu = menu(watcher.nextRegistration()!!)
        menu.GetLayout(0, -1, emptyList())

        menu.Event(2, "clicked", Variant(0), UInt32(0))

        assertEquals(listOf("quit"), chosen)
    }

    @Test
    fun otherEventsAndUnknownIdsRunNothing() {
        tray.install("stfu-ok", { twoEntries }, {})
        val menu = menu(watcher.nextRegistration()!!)
        menu.GetLayout(0, -1, emptyList())

        listOf("hovered", "opened", "closed").forEach { menu.Event(1, it, Variant(0), UInt32(0)) }
        listOf(0, 3, -1).forEach { menu.Event(it, "clicked", Variant(0), UInt32(0)) }

        assertEquals(emptyList(), chosen)
    }

    @Test
    fun anEventGroupRunsTheClickedEntriesAndGivesBackTheUnknownIds() {
        tray.install("stfu-ok", { twoEntries }, {})
        val menu = menu(watcher.nextRegistration()!!)
        menu.GetLayout(0, -1, emptyList())

        val unknown = menu.EventGroup(listOf(1, 7, 2).map { MenuEvent(it, "clicked", Variant(0), UInt32(0)) })

        assertEquals(listOf<Any>(listOf("open", "quit"), listOf(7)), listOf(chosen.toList(), unknown))
    }

    /** The run state changes ("Alles starten" becomes "Alles stoppen"): the host learns of it and asks again. */
    @Test
    fun refreshMenuAnnouncesANewRevisionWithTheNewEntries() {
        var entries = listOf(TrayEntry("Alles starten", true) { chosen += "start" })
        tray.install("stfu-ok", { entries }, {})
        val name = watcher.nextRegistration()!!
        val updates = java.util.concurrent.LinkedBlockingQueue<List<Long>>()
        host.addSigHandler(DBusMenuBus.LayoutUpdated::class.java) { updates += listOf(it.revision.toLong(), it.parent.toLong()) }
        val first = menu(name).GetLayout(0, -1, emptyList()).revision.toLong()

        entries = listOf(TrayEntry("Alles stoppen", false) { chosen += "stop" })
        tray.refreshMenu()
        val update = updates.poll(10, java.util.concurrent.TimeUnit.SECONDS)
        val again = menu(name).GetLayout(0, -1, emptyList())
        menu(name).Event(1, "clicked", Variant(0), UInt32(0))

        assertEquals(listOf(again.revision.toLong(), 0L), update)
        assertTrue(again.revision.toLong() > first)
        assertEquals(listOf(1, sortedMapOf<String, Any?>("enabled" to false, "label" to "Alles stoppen", "visible" to true), emptyList<Any?>()), describe(again.layout)[2].let { (it as List<*>)[0] })
        assertEquals(listOf("stop"), chosen)
    }

    @Test
    fun groupPropertiesAndOnePropertyAreThoseOfTheLayout() {
        tray.install("stfu-ok", { twoEntries }, {})
        val menu = menu(watcher.nextRegistration()!!)
        menu.GetLayout(0, -1, emptyList())

        val group = menu.GetGroupProperties(listOf(2, 1), emptyList()).map { listOf(it.id, it.properties.mapValues { p -> p.value.value }.toSortedMap()) }
        val label = menu.GetProperty(1, "label").value

        val properties = { label: String -> sortedMapOf<String, Any?>("enabled" to true, "label" to label, "visible" to true) }
        assertEquals(listOf<Any?>(listOf(listOf(2, properties("Beenden")), listOf(1, properties("Fenster anzeigen"))), "Fenster anzeigen"), listOf(group, label))
    }

    /** The menu is kept current by refreshMenu, so the host need not ask again before showing it. */
    @Test
    fun aboutToShowNeedsNoUpdate() {
        tray.install("stfu-ok", { twoEntries }, {})
        val menu = menu(watcher.nextRegistration()!!)

        val group = menu.AboutToShowGroup(listOf(0, 1))

        assertEquals(listOf<Any?>(false, emptyList<Int>(), emptyList<Int>()), listOf(menu.AboutToShow(0), group.updatesNeeded, group.idErrors))
    }

    @Test
    fun theMenuSaysItsVersionDirectionAndStatus() {
        tray.install("stfu-ok", { twoEntries }, {})
        val menu = host.getRemoteObject(watcher.nextRegistration()!!, "/MenuBar", Properties::class.java)

        val names = listOf("Version", "TextDirection", "Status", "IconThemePath")
        val one = names.map { menu.Get<Any?>(MENU, it).let { value -> if (value is UInt32) value.toLong() else value } }
        val all = menu.GetAll(MENU).mapValues { (_, value) -> value.value.let { if (it is UInt32) it.toLong() else it } }

        val expected = listOf<Any?>(3L, "ltr", "normal", emptyList<String>())
        assertEquals(listOf(expected, expected), listOf(one, names.map { all[it] }))
    }

    private companion object {
        const val ITEM = "org.kde.StatusNotifierItem"
        const val MENU = "com.canonical.dbusmenu"
    }
}
