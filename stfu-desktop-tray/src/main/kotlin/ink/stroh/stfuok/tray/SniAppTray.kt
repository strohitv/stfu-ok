package ink.stroh.stfuok.tray

import ink.stroh.stfuok.notifications.AwtTray
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.interfaces.DBus
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.Variant
import java.awt.image.BufferedImage
import java.util.concurrent.atomic.AtomicInteger

/**
 * DEC Q371 (a): the tray icon on Linux as a StatusNotifierItem (KDE's specification) on the session bus at [address]
 * (null: the user's), for a host such as Plasma's panel; its own unshared connection, closed by [remove]. [id] names
 * the program, [icon] is drawn in the sizes a panel picks from.
 */
class SniAppTray(private val id: String, private val address: String? = null, icon: BufferedImage = AwtTray.icon()) : AppTray {
    private val pixmaps = SIZES.map { Pixmap.of(icon, it) }
    private var connection: DBusConnection? = null

    override fun install(tooltip: String, menu: () -> List<TrayEntry>, onOpen: () -> Unit): Boolean = runCatching {
        val builder = if (address == null) DBusConnectionBuilder.forSessionBus() else DBusConnectionBuilder.forAddress(address)
        val opened = builder.withShared(false).build()
        try {
            check(hostRegistered(opened)) { "no host shows status notifier items" }
            val name = "$NAME_PREFIX-${ProcessHandle.current().pid()}-${numbers.incrementAndGet()}"
            opened.requestBusName(name)
            opened.exportObject(OBJECT_PATH, Item(tooltip, onOpen))
            // Plasma's panel restarts: a new watcher takes the name and knows no items yet.
            opened.addSigHandler(DBus.NameOwnerChanged::class.java) { changed ->
                if (changed.name == StatusNotifierWatcherBus.BUS_NAME && changed.newOwner.isNotEmpty()) runCatching { register(opened, name) }
            }
            register(opened, name)
            connection = opened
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

    override fun refreshMenu() {}

    override fun remove() {
        connection?.close()
        connection = null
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

    private companion object {
        const val NAME_PREFIX = "org.kde.StatusNotifierItem"
        const val OBJECT_PATH = "/StatusNotifierItem"
        const val MENU_PATH = "/MenuBar"
        val numbers = AtomicInteger()
        val SIZES = listOf(16, 22, 24, 32, 48)
    }
}
