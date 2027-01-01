package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder

/**
 * Linux shutdown through systemd-logind (DEC H5): polkit lets the user of the active local session power off
 * without a password; CanPowerOff tells beforehand, and only "yes" leads to PowerOff, never interactive, so no
 * password prompt appears. A connection to the bus at [address] (null: the system bus) is opened per use.
 */
class LogindShutdown(private val address: String? = null) : Shutdown {

    override fun shutDown(): EndActionResult = try {
        connect(address).use { connection ->
            val manager = manager(connection)
            when (val answer = manager.canPowerOff()) {
                "yes" -> EndActionResult.Done.also { manager.powerOff(false) }
                else -> EndActionResult.Failed("logind does not allow powering off: $answer")
            }
        }
    } catch (e: Exception) {
        EndActionResult.Failed("logind cannot be asked: ${e.javaClass.simpleName}: ${e.message}")
    }

    companion object {
        /** What logind answers to CanPowerOff, without powering off; fails without a bus or logind. */
        fun probe(address: String? = null): Result<String> = runCatching { connect(address).use { manager(it).canPowerOff() } }

        private fun connect(address: String?): DBusConnection =
            (if (address == null) DBusConnectionBuilder.forSystemBus() else DBusConnectionBuilder.forAddress(address)).withShared(false).build()

        private fun manager(connection: DBusConnection): LoginManager =
            connection.getRemoteObject(LoginManager.BUS_NAME, LoginManager.OBJECT_PATH, LoginManager::class.java)
    }
}
