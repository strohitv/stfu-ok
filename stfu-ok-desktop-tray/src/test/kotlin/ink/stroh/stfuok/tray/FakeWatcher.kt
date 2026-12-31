package ink.stroh.stfuok.tray

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.Variant
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Test double of Plasma's StatusNotifierWatcher on a private bus: it owns the watcher's name, takes the
 * registrations and says whether a host (the panel that shows the items) is registered.
 */
class FakeWatcher(address: String, private val hostRegistered: Boolean = true) : StatusNotifierWatcherBus, Properties, AutoCloseable {
    private val connection: DBusConnection = DBusConnectionBuilder.forAddress(address).withShared(false).build()
    private val registered = LinkedBlockingQueue<String>()

    init {
        connection.requestBusName(StatusNotifierWatcherBus.BUS_NAME)
        connection.exportObject(StatusNotifierWatcherBus.OBJECT_PATH, this)
    }

    /** The next name an item registered with, or null after 10 seconds. */
    fun nextRegistration(): String? = registered.poll(10, TimeUnit.SECONDS)

    override fun RegisterStatusNotifierItem(service: String) {
        registered += service
    }

    override fun getObjectPath() = StatusNotifierWatcherBus.OBJECT_PATH

    @Suppress("UNCHECKED_CAST")
    override fun <A : Any?> Get(interfaceName: String, propertyName: String): A = when (propertyName) {
        "IsStatusNotifierHostRegistered" -> hostRegistered
        "ProtocolVersion" -> 0
        else -> throw IllegalArgumentException(propertyName)
    } as A

    override fun <A : Any?> Set(interfaceName: String, propertyName: String, value: A) = throw UnsupportedOperationException()

    override fun GetAll(interfaceName: String): Map<String, Variant<*>> =
        mapOf("IsStatusNotifierHostRegistered" to Variant(hostRegistered), "ProtocolVersion" to Variant(0))

    override fun close() = connection.close()
}
