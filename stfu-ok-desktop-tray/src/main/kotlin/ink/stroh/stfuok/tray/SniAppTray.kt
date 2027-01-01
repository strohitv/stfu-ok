package ink.stroh.stfuok.tray

import ink.stroh.stfuok.notifications.AwtTray
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.interfaces.DBus
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import java.awt.image.BufferedImage
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * DEC Q371 (a): the tray icon on Linux as a StatusNotifierItem (KDE's specification) on the session bus at [address]
 * (null: the user's), for a host such as Plasma's panel; its own unshared connection, closed by [remove]. [id] names
 * the program, [icon] is drawn in the sizes a panel picks from.
 */
class SniAppTray(private val id: String, private val address: String? = null, icon: BufferedImage = AwtTray.icon()) : AppTray {
    private val pixmaps = SIZES.map { Pixmap.of(icon, it) }
    private var connection: DBusConnection? = null
    private var shownMenu: Menu? = null

    override fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean = runCatching {
        val builder = if (address == null) DBusConnectionBuilder.forSessionBus() else DBusConnectionBuilder.forAddress(address)
        val opened = builder.withShared(false).build()
        try {
            check(hostRegistered(opened)) { "no host shows status notifier items" }
            val name = "$NAME_PREFIX-${ProcessHandle.current().pid()}-${numbers.incrementAndGet()}"
            opened.requestBusName(name)
            opened.exportObject(OBJECT_PATH, Item(tooltip, onOpen))
            val exportedMenu = Menu(menu)
            opened.exportObject(MENU_PATH, exportedMenu)
            // Plasma's panel restarts: a new watcher takes the name and knows no items yet.
            opened.addSigHandler(DBus.NameOwnerChanged::class.java) { changed ->
                if (changed.name == StatusNotifierWatcherBus.BUS_NAME && changed.newOwner.isNotEmpty()) runCatching { register(opened, name) }
            }
            register(opened, name)
            connection = opened
            shownMenu = exportedMenu
        } catch (e: Exception) {
            opened.close()
            throw e
        }
    }.isSuccess

    /** Whether a host (a panel that shows the items) is registered at the watcher; fails without a watcher. */
    private fun hostRegistered(connection: DBusConnection): Boolean =
        connection.getRemoteObject(StatusNotifierWatcherBus.BUS_NAME, StatusNotifierWatcherBus.OBJECT_PATH, Properties::class.java)
            .Get<Boolean>(StatusNotifierWatcherBus.BUS_NAME, "IsStatusNotifierHostRegistered")

    private fun register(connection: DBusConnection, name: String) =
        connection.getRemoteObject(StatusNotifierWatcherBus.BUS_NAME, StatusNotifierWatcherBus.OBJECT_PATH, StatusNotifierWatcherBus::class.java)
            .RegisterStatusNotifierItem(name)

    /** The host asks for the layout again when it hears of a new revision. */
    override fun refreshMenu() {
        val bus = connection ?: return
        val revision = shownMenu?.newRevision() ?: return
        bus.sendMessage(DBusMenuBus.LayoutUpdated(MENU_PATH, revision, 0))
    }

    override fun remove() {
        connection?.close()
        connection = null
        shownMenu = null
    }

    /** The exported item: its properties as a host reads them, and its clicks. A left click opens the window. */
    private inner class Item(private val title: String, private val onOpen: () -> Unit) : StatusNotifierItemBus, Properties {
        override fun Activate(x: Int, y: Int) = onOpen()

        override fun SecondaryActivate(x: Int, y: Int) {}

        override fun ContextMenu(x: Int, y: Int) {}

        override fun Scroll(delta: Int, orientation: String) {}

        private fun properties(): Map<String, Variant<*>> = mapOf(
            "Category" to Variant("ApplicationStatus"),
            "Id" to Variant(id),
            "Title" to Variant(title),
            "Status" to Variant("Active"),
            "ItemIsMenu" to Variant(false),
            "IconName" to Variant(""),
            "IconPixmap" to Variant(pixmaps, "a(iiay)"),
            "ToolTip" to Variant(ToolTip("", emptyList(), title, ""), "(sa(iiay)ss)"),
            "Menu" to Variant(DBusPath(MENU_PATH)),
        )

        /** The typed variant itself: dbus-java cannot wrap a list or a struct without its D-Bus type. */
        @Suppress("UNCHECKED_CAST")
        override fun <A : Any?> Get(interfaceName: String, propertyName: String): A =
            (properties()[propertyName] ?: throw IllegalArgumentException("no property $propertyName")) as A

        override fun <A : Any?> Set(interfaceName: String, propertyName: String, value: A) =
            throw UnsupportedOperationException("the item's properties are read-only")

        override fun GetAll(interfaceName: String): Map<String, Variant<*>> = properties()

        override fun getObjectPath() = OBJECT_PATH
    }

    /**
     * The exported menu (BUG1b): built from the entries each time a host asks for it, so it shows the current state;
     * the ids 1, 2, ... of the last layout are the entries a click refers to.
     */
    private class Menu(private val entries: () -> List<TrayEntry>) : DBusMenuBus, Properties {
        /** The menu's own properties (protocol version 3, left to right, normal status, no icon themes). */
        private val own: Map<String, Variant<*>> = mapOf(
            "Version" to Variant(UInt32(3)),
            "TextDirection" to Variant("ltr"),
            "Status" to Variant("normal"),
            "IconThemePath" to Variant(emptyList<String>(), "as"),
        )

        @Suppress("UNCHECKED_CAST")
        override fun <A : Any?> Get(interfaceName: String, propertyName: String): A =
            (own[propertyName] ?: throw IllegalArgumentException("no property $propertyName")) as A

        override fun <A : Any?> Set(interfaceName: String, propertyName: String, value: A) =
            throw UnsupportedOperationException("the menu's properties are read-only")

        override fun GetAll(interfaceName: String): Map<String, Variant<*>> = own

        @Volatile private var shown: List<TrayEntry> = emptyList()
        private val revision = AtomicLong()

        fun newRevision() = UInt32(revision.incrementAndGet())

        override fun GetLayout(parentId: Int, recursionDepth: Int, propertyNames: List<String>): LayoutReply<UInt32, MenuLayout> {
            shown = entries()
            val children = shown.mapIndexed { index, entry -> Variant(MenuLayout(index + 1, properties(entry), emptyList()), LAYOUT) }
            return LayoutReply(UInt32(revision.get()), MenuLayout(ROOT, mapOf("children-display" to Variant("submenu")), children))
        }

        /** A single "_" would mark the access key and not be shown. */
        private fun properties(entry: TrayEntry): Map<String, Variant<*>> = mapOf(
            "label" to Variant(entry.label.replace("_", "__")),
            "enabled" to Variant(entry.enabled),
            "visible" to Variant(true),
        )

        override fun GetGroupProperties(ids: List<Int>, propertyNames: List<String>): List<ItemProperties> =
            ids.mapNotNull { id -> shown.getOrNull(id - 1)?.let { ItemProperties(id, properties(it)) } }

        override fun GetProperty(id: Int, name: String): Variant<*> =
            shown.getOrNull(id - 1)?.let(::properties)?.get(name) ?: throw IllegalArgumentException("no property $name of item $id")

        /** Only "clicked" runs an entry; "hovered", "opened", "closed" and ids not in the menu do nothing. */
        override fun Event(id: Int, eventId: String, data: Variant<*>, timestamp: UInt32) {
            if (eventId == "clicked") shown.getOrNull(id - 1)?.action?.invoke()
        }

        override fun EventGroup(events: List<MenuEvent>): List<Int> {
            events.forEach { Event(it.id, it.eventId, it.data, it.timestamp) }
            return events.map { it.id }.filter { it !in 1..shown.size }
        }

        override fun AboutToShow(id: Int) = false

        override fun AboutToShowGroup(ids: List<Int>) = AboutToShowGroupReply<List<Int>, List<Int>>(emptyList(), emptyList())

        override fun getObjectPath() = MENU_PATH

        private companion object {
            const val ROOT = 0
            const val LAYOUT = "(ia{sv}av)"
        }
    }

    private companion object {
        const val NAME_PREFIX = "org.kde.StatusNotifierItem"
        const val OBJECT_PATH = "/StatusNotifierItem"
        const val MENU_PATH = "/MenuBar"
        val numbers = AtomicInteger()
        val SIZES = listOf(16, 22, 24, 32, 48)
    }
}
