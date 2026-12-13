package ink.stroh.stfuok.adapter.system

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.interfaces.DBusInterface

/** The parts of systemd-logind's manager that stfu-ok uses (DEC H5), on the system bus. */
@DBusInterfaceName("org.freedesktop.login1.Manager")
interface LoginManager : DBusInterface {
    /** "yes", "no", "challenge" (would ask for a password) or "na". */
    @DBusMemberName("CanPowerOff")
    fun canPowerOff(): String

    @DBusMemberName("PowerOff")
    fun powerOff(interactive: Boolean)

    companion object {
        const val BUS_NAME = "org.freedesktop.login1"
        const val OBJECT_PATH = "/org/freedesktop/login1"
    }
}
