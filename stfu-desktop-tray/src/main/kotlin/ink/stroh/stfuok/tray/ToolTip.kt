package ink.stroh.stfuok.tray

import org.freedesktop.dbus.Struct
import org.freedesktop.dbus.annotations.Position

/** A StatusNotifierItem's tooltip (D-Bus type (sa(iiay)ss)): icon name, icon, title, description (DEC Q371). */
class ToolTip(
    @field:Position(0) val iconName: String,
    @field:Position(1) val icon: List<Pixmap>,
    @field:Position(2) val title: String,
    @field:Position(3) val description: String,
) : Struct()
