package ink.stroh.stfuok.adapter.persistence

import java.nio.file.Files
import java.nio.file.Path

/** spec/11 "persistence checks": at startup the database must be a file, never an in-memory fallback. */
object PersistenceCheck {
    /** The database file of [jdbcUrl]; throws with a clear message if it is in memory or missing. */
    fun verify(jdbcUrl: String): Path {
        val location = jdbcUrl.removePrefix("jdbc:sqlite:").removePrefix("file:").substringBefore('?')
        check(location.isNotBlank() && location != ":memory:" && "mode=memory" !in jdbcUrl) {
            "The database is not file-based; data would be lost at exit"
        }
        val file = Path.of(location)
        check(Files.isRegularFile(file)) { "The database file $file does not exist" }
        return file
    }
}
