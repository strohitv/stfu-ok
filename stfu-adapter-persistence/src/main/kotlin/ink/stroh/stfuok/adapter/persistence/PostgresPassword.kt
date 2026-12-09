package ink.stroh.stfuok.adapter.persistence

import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q74: where the PostgreSQL password comes from until the credential store (E2) adds the keyring: the
 * environment variable [VARIABLE] first, then the password file named in the settings. Never the config file.
 */
object PostgresPassword {
    const val VARIABLE = "STFU_DATABASE_PASSWORD"

    fun resolve(environment: Map<String, String>, passwordFile: Path?): String? =
        environment[VARIABLE] ?: passwordFile?.let { Files.readString(it).removeSuffix("\n").removeSuffix("\r") }
}
