package ink.stroh.stfuok.adapter.desktop

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder

/** An own (unshared) connection to the notification server on a session bus (DEC E1); closed when the app ends. */
class NotificationsSession private constructor(private val connection: DBusConnection, val bus: NotificationsBus) : AutoCloseable {

    override fun close() = connection.close()

    companion object {
        /**
         * Connects to the session bus at [address] (null: the user's session bus) and asks the notification server
         * what it can do; fails when there is no bus or no server.
         */
        fun open(address: String? = null): Result<NotificationsSession> = runCatching {
            val builder = if (address == null) DBusConnectionBuilder.forSessionBus() else DBusConnectionBuilder.forAddress(address)
            val connection = builder.withShared(false).build()
            try {
                val bus = connection.getRemoteObject(NotificationsBus.BUS_NAME, NotificationsBus.OBJECT_PATH, NotificationsBus::class.java)
                bus.getCapabilities()
                NotificationsSession(connection, bus)
            } catch (e: RuntimeException) {
                connection.close()
                throw e
            }
        }
    }
}
