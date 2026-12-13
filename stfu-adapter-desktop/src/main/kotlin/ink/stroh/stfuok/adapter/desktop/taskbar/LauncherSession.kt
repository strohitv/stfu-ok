package ink.stroh.stfuok.adapter.desktop.taskbar

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.types.Variant

/** An own (unshared) session bus connection that sends the launcher signal (DEC G4); closed when the app ends. */
class LauncherSession private constructor(private val connection: DBusConnection) : AutoCloseable {

    val signals: LauncherSignals = object : LauncherSignals {
        override fun update(appUri: String, progress: Double, progressVisible: Boolean, urgent: Boolean) {
            val properties = mapOf<String, Variant<*>>(
                "progress" to Variant(progress),
                "progress-visible" to Variant(progressVisible),
                "urgent" to Variant(urgent),
            )
            connection.sendMessage(LauncherEntry.Update(OBJECT_PATH, appUri, properties))
        }
    }

    override fun close() = connection.close()

    companion object {
        const val OBJECT_PATH = "/ink/stroh/stfuok/launcher"

        /** Connects to the session bus at [address] (null: the user's session bus); fails when there is none. */
        fun open(address: String? = null): Result<LauncherSession> = runCatching {
            val builder = if (address == null) DBusConnectionBuilder.forSessionBus() else DBusConnectionBuilder.forAddress(address)
            LauncherSession(builder.withShared(false).build())
        }
    }
}
