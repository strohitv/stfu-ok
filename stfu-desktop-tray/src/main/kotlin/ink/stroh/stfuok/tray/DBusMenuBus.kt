package ink.stroh.stfuok.tray

import org.freedesktop.dbus.Struct
import org.freedesktop.dbus.Tuple
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.Position
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.messages.DBusSignal
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant

/** The menu of a StatusNotifierItem: com.canonical.dbusmenu, protocol version 3 (DEC Q371, BUG1b). */
@DBusInterfaceName("com.canonical.dbusmenu")
@Suppress("FunctionName")
@JvmSuppressWildcards
interface DBusMenuBus : DBusInterface {
    /** The menu below [parentId], [recursionDepth] levels deep (-1: all); [propertyNames] empty: every property. */
    fun GetLayout(parentId: Int, recursionDepth: Int, propertyNames: List<String>): LayoutReply<UInt32, MenuLayout>

    fun GetGroupProperties(ids: List<Int>, propertyNames: List<String>): List<ItemProperties>

    fun GetProperty(id: Int, name: String): Variant<*>

    /** [eventId] "clicked", "hovered", "opened" or "closed". */
    fun Event(id: Int, eventId: String, data: Variant<*>, timestamp: UInt32)

    /** Gives back the ids that are not in the menu. */
    fun EventGroup(events: List<MenuEvent>): List<Int>

    /** Whether the menu must be asked for again before it is shown. */
    fun AboutToShow(id: Int): Boolean

    fun AboutToShowGroup(ids: List<Int>): AboutToShowGroupReply<List<Int>, List<Int>>

    /** The menu below [parent] changed; [revision] is the new one. */
    class LayoutUpdated(path: String, val revision: UInt32, val parent: Int) : DBusSignal(path, revision, parent)
}

/** One item with its children (D-Bus type (ia{sv}av)); each child is a variant holding such an item. */
@JvmSuppressWildcards
class MenuLayout(
    @field:Position(0) val id: Int,
    @field:Position(1) val properties: Map<String, Variant<*>>,
    @field:Position(2) val children: List<Variant<*>>,
) : Struct()

/** GetLayout's two answers. Generic, as dbus-java reads a tuple's D-Bus types from its type arguments. */
class LayoutReply<R, L>(@field:Position(0) val revision: R, @field:Position(1) val layout: L) : Tuple()

@JvmSuppressWildcards
class ItemProperties(@field:Position(0) val id: Int, @field:Position(1) val properties: Map<String, Variant<*>>) : Struct()

@JvmSuppressWildcards
class MenuEvent(
    @field:Position(0) val id: Int,
    @field:Position(1) val eventId: String,
    @field:Position(2) val data: Variant<*>,
    @field:Position(3) val timestamp: UInt32,
) : Struct()

/** AboutToShowGroup's two answers (generic like [LayoutReply]). */
class AboutToShowGroupReply<U, E>(@field:Position(0) val updatesNeeded: U, @field:Position(1) val idErrors: E) : Tuple()
