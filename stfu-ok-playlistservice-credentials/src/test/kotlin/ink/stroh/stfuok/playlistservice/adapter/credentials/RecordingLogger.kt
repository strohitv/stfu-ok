package ink.stroh.stfuok.playlistservice.adapter.credentials

import java.text.MessageFormat
import java.util.ResourceBundle

/** A System.Logger that keeps every entry as "LEVEL message", formatted like the JDK does. */
class RecordingLogger : System.Logger {
    val entries = mutableListOf<String>()

    override fun getName() = "recording"

    override fun isLoggable(level: System.Logger.Level) = true

    /** The JDK's default passes a null parameter array, which a Kotlin vararg does not accept. */
    override fun log(level: System.Logger.Level, msg: String?) {
        entries += "${level.name} $msg"
    }

    override fun log(level: System.Logger.Level, bundle: ResourceBundle?, msg: String?, thrown: Throwable?) {
        entries += "${level.name} $msg"
    }

    override fun log(level: System.Logger.Level, bundle: ResourceBundle?, format: String?, vararg params: Any?) {
        entries += "${level.name} ${if (params.isEmpty()) format else MessageFormat.format(format, *params)}"
    }
}
