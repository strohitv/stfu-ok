package ink.stroh.stfuok.playlistservice.control

import java.text.MessageFormat
import java.util.ResourceBundle

/** A System.Logger that keeps "LEVEL text" lines. */
class RecordingLogger : System.Logger {
    val entries = mutableListOf<String>()

    override fun getName() = "recording"

    override fun isLoggable(level: System.Logger.Level) = true

    override fun log(level: System.Logger.Level, bundle: ResourceBundle?, message: String, thrown: Throwable?) {
        entries += "$level $message"
    }

    override fun log(level: System.Logger.Level, bundle: ResourceBundle?, format: String, vararg params: Any?) {
        entries += "$level ${MessageFormat.format(format, *params)}"
    }
}
