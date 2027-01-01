package ink.stroh.stfuok.startup

import ink.stroh.stfuok.adapter.persistence.DatabaseLocation
import java.nio.file.Path
import java.util.Properties

/** The folder of the instance lock (DEC Q229): beside the database file, found before Spring starts. */
object InstanceFolder {
    private const val ARGUMENT = "--stfuok.database.file="
    private const val PROPERTY = "stfuok.database.file"
    private const val VARIABLE = "STFUOK_DATABASE_FILE"

    fun of(args: Array<String>, properties: Properties, env: Map<String, String>, osName: String, home: String): Path {
        val file = args.firstOrNull { it.startsWith(ARGUMENT) }?.removePrefix(ARGUMENT)?.takeIf { it.isNotBlank() }
            ?: properties.getProperty(PROPERTY)?.takeIf { it.isNotBlank() }
            ?: env[VARIABLE]?.takeIf { it.isNotBlank() }
        return (file?.let(Path::of) ?: DatabaseLocation.defaultFile(osName, home, env)).toAbsolutePath().parent
    }
}
