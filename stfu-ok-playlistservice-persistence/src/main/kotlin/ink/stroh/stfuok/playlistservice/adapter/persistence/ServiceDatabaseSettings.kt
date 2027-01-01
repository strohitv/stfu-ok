package ink.stroh.stfuok.playlistservice.adapter.persistence

import java.nio.file.Path

/** PS3 P5, DEC Q290: SQLite is the default, PostgreSQL the alternative. */
enum class ServiceDatabaseVendor { SQLITE, POSTGRESQL }

/** The connection to a PostgreSQL server; the password itself is never part of it. */
data class ServicePostgresSettings(val host: String, val port: Int, val name: String, val user: String, val passwordFile: Path?) {
    /** Without the password file: its name alone suggests a secret to the log rules. */
    override fun toString() = "ServicePostgresSettings(host=$host, port=$port, name=$name, user=$user)"
}

/** The database of the service, read once at start from the stfuok.playlistservice.database.* keys (PS3 P5). */
data class ServiceDatabaseSettings(val vendor: ServiceDatabaseVendor, val sqliteFile: Path, val postgres: ServicePostgresSettings) {
    companion object {
        const val PREFIX = "stfuok.playlistservice.database"

        /** Reads the keys through [property]; a blank value counts as missing; the SQLite file lies in [folder]. */
        fun from(property: (String) -> String?, folder: Path): ServiceDatabaseSettings {
            fun value(key: String) = property("$PREFIX.$key")?.takeIf { it.isNotBlank() }?.trim()
            return ServiceDatabaseSettings(
                value("vendor")?.let(::vendor) ?: ServiceDatabaseVendor.SQLITE,
                ServiceFolder.databaseFile(folder),
                ServicePostgresSettings(
                    host = value("postgresql.host") ?: "localhost",
                    port = value("postgresql.port")?.let(::port) ?: 5432,
                    name = value("postgresql.name") ?: DEFAULT_NAME,
                    user = value("postgresql.user") ?: DEFAULT_NAME,
                    passwordFile = value("postgresql.password-file")?.let(Path::of),
                ),
            )
        }

        private const val DEFAULT_NAME = "stfu_ok_playlistservice"

        private fun vendor(name: String) = ServiceDatabaseVendor.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: throw ServiceDatabaseException("Unknown database '$name' in $PREFIX.vendor; use sqlite or postgresql")

        private fun port(text: String) = text.toIntOrNull()?.takeIf { it in 1..65535 }
            ?: throw ServiceDatabaseException("Invalid PostgreSQL port '$text' in $PREFIX.postgresql.port; use 1 to 65535")
    }
}

/** Ends the start of the service: its database is not usable. The message is English and never holds a password. */
class ServiceDatabaseException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
