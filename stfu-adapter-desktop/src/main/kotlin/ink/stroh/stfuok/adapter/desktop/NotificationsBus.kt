package ink.stroh.stfuok.adapter.desktop

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant

/** The parts of the freedesktop Desktop Notifications specification (1.2) that stfu-ok uses (DEC E1). */
@DBusInterfaceName("org.freedesktop.Notifications")
@JvmSuppressWildcards
interface NotificationsBus : DBusInterface {
    /** Shows a notification; gives its id. */
    @DBusMemberName("Notify")
    fun sendNotification(
        appName: String,
        replacesId: UInt32,
        appIcon: String,
        summary: String,
        body: String,
        actions: List<String>,
        hints: Map<String, Variant<*>>,
        expireTimeout: Int,
    ): UInt32

    /** What the server can do, for example "body-markup". */
    @DBusMemberName("GetCapabilities")
    fun getCapabilities(): List<String>

    companion object {
        const val BUS_NAME = "org.freedesktop.Notifications"
        const val OBJECT_PATH = "/org/freedesktop/Notifications"
    }
}
