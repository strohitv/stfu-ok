package ink.stroh.stfuok.playlistservice.app.start

import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import org.springframework.boot.web.server.PortInUseException
import java.io.PrintStream

/** Starts the service and turns a failed start into an exit code and one English line (PS5 P8). */
object ServiceLauncher {
    fun launch(err: PrintStream, start: () -> Unit): Int = try {
        start()
        0
    } catch (failure: Exception) {
        err.println(messageOf(failure))
        1
    }

    private fun messageOf(failure: Throwable): String {
        val causes = generateSequence(failure) { it.cause }.toList()
        causes.filterIsInstance<ServiceStartException>().firstOrNull()?.let { return it.message.orEmpty() }
        causes.filterIsInstance<PortInUseException>().firstOrNull()?.let {
            return "Port ${it.port} is in use by another program; choose another one with ${ServiceSettings.PORT}"
        }
        return "STFU-OK Playlistservice could not start: $failure"
    }
}
