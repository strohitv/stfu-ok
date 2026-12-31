package ink.stroh.stfuok.tray

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.interfaces.DBusInterface

/** The part of the StatusNotifierWatcher (KDE's StatusNotifierItem specification) that a tray item uses (DEC Q371). */
@DBusInterfaceName("org.kde.StatusNotifierWatcher")
interface StatusNotifierWatcherBus : DBusInterface {
    @Suppress("FunctionName")
    fun RegisterStatusNotifierItem(service: String)

    companion object {
        const val BUS_NAME = "org.kde.StatusNotifierWatcher"
        const val OBJECT_PATH = "/StatusNotifierWatcher"
    }
}
