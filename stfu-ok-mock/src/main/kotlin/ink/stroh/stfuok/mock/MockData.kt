package ink.stroh.stfuok.mock

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.nio.file.Path
import java.util.Properties

/**
 * CS7a1 P9 (DEC Q391): the mock keeps its own data, so a real setup is never touched. Its default database is
 * "stfu-ok-mock.db" in its own folder "stfu-ok-mock" beside the real "stfu-ok" (the instance lock, the credential file
 * and the extra JARs live beside the database), its log in "logs" beside the database. A database file given as for
 * stfu-ok (argument, system property, environment) wins. Set as system properties before Spring and the instance
 * lock read them.
 */
object MockData {
    const val FOLDER = "stfu-ok-mock"
    const val FILE = "stfu-ok-mock.db"
    private const val DATABASE = "stfuok.database.file"
    private const val LOG_PATH = "logging.file.path"

    fun prepare(args: Array<String>, properties: Properties, env: Map<String, String>, osName: String, home: String) {
        val given = argument(args, DATABASE) ?: properties.getProperty(DATABASE)?.takeIf { it.isNotBlank() }
            ?: env["STFUOK_DATABASE_FILE"]?.takeIf { it.isNotBlank() }
        val database = given?.let(Path::of) ?: ApplicationDataDirectory.of(osName, home, env).resolve(FOLDER).resolve(FILE)
        if (given == null) properties.setProperty(DATABASE, database.toString())
        val logGiven = listOf(LOG_PATH, "logging.file.name").any { argument(args, it) != null || properties.getProperty(it) != null }
        if (!logGiven) properties.setProperty(LOG_PATH, (database.parent ?: database.toAbsolutePath().parent).resolve("logs").toString())
    }

    private fun argument(args: Array<String>, name: String): String? =
        args.firstOrNull { it.startsWith("--$name=") }?.substringAfter('=')?.takeIf { it.isNotBlank() }
}
