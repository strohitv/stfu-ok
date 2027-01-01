package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q74, Q92: where the PostgreSQL password comes from: the environment variable [VARIABLE] first, then the
 * password file named in the settings, then the credential store ([CREDENTIAL]). Never the config file.
 */
object PostgresPassword {
    const val VARIABLE = "STFUOK_DATABASE_PASSWORD"

    /** DEC Q92: the global entry in the credential store; the first-run UI (F) writes it. */
    val CREDENTIAL = CredentialKey(null, "postgresql-password")

    fun resolve(environment: Map<String, String>, passwordFile: Path?, credentials: CredentialStore): String? =
        environment[VARIABLE] ?: passwordFile?.let(::read) ?: credentials.load(CREDENTIAL)

    private fun read(file: Path): String = try {
        Files.readString(file).removeSuffix("\n").removeSuffix("\r")
    } catch (failure: IOException) {
        throw DatabaseStartException(DatabaseProblem.PASSWORD_FILE_UNREADABLE, listOf(file.toString()), failure)
    }
}
