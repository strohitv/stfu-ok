package ink.stroh.stfuok.adapter.desktop.taskbar

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.messages.DBusSignal
import org.freedesktop.dbus.types.Variant

/**
 * The Unity Launcher API signal (DEC G4), as KDE Plasma's task manager listens for it (plasma-desktop
 * smartlauncherbackend): interface com.canonical.Unity.LauncherEntry, member Update(s app_uri, a{sv} properties),
 * from any sender and object path.
 */
@DBusInterfaceName("com.canonical.Unity.LauncherEntry")
interface LauncherEntry : DBusInterface {
    @JvmSuppressWildcards
    class Update(path: String, val appUri: String, val properties: Map<String, Variant<*>>) : DBusSignal(path, appUri, properties)
}
