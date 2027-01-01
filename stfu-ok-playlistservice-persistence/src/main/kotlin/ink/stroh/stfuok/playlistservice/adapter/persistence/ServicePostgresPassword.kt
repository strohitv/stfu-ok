package ink.stroh.stfuok.playlistservice.adapter.persistence

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/**
 * PS3 P5: where the service's PostgreSQL password comes from: the environment variable [VARIABLE] first, then the
 * password file named in the settings. Never playlistservice.properties, never a credential store.
 */
object ServicePostgresPassword {
    const val VARIABLE = "STFUOK_PLAYLISTSERVICE_DATABASE_PASSWORD"

    fun resolve(environment: Map<String, String>, passwordFile: Path?): String? =
        environment[VARIABLE] ?: passwordFile?.let(::read)

    private fun read(file: Path): String = try {
        Files.readString(file).removeSuffix("\n").removeSuffix("\r")
    } catch (failure: IOException) {
        throw ServiceDatabaseException("The PostgreSQL password file $file cannot be read", failure)
    }
}
