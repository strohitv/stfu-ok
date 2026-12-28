package ink.stroh.stfuok.tray

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.interfaces.DBusInterface

/** The methods of a StatusNotifierItem (KDE's specification) that a host calls on a click or a scroll (DEC Q371). */
@DBusInterfaceName("org.kde.StatusNotifierItem")
@Suppress("FunctionName")
interface StatusNotifierItemBus : DBusInterface {
    /** A left click at the screen position [x], [y]. */
    fun Activate(x: Int, y: Int)

    /** A middle click. */
    fun SecondaryActivate(x: Int, y: Int)

    /** A right click, where the item shows no menu of its own (BUG1b gives it one). */
    fun ContextMenu(x: Int, y: Int)

    fun Scroll(delta: Int, orientation: String)
}
