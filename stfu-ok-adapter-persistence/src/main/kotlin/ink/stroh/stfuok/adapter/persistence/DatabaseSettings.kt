package ink.stroh.stfuok.adapter.persistence

import java.nio.file.Path

/** spec/11 "database selection", DEC Q75: SQLite is the default, PostgreSQL the alternative. */
enum class DatabaseVendor { SQLITE, POSTGRESQL }

/** The connection to the user's PostgreSQL server; the password itself is never part of it (DEC Q74). */
data class PostgresSettings(val host: String, val port: Int, val name: String, val user: String, val passwordFile: Path?) {
    /** Without the password file: its name alone suggests a secret to the log rules (B3). */
    override fun toString() = "PostgresSettings(host=$host, port=$port, name=$name, user=$user)"
}

/** Where the database of this run lives; read once at startup, a change needs a restart. */
data class DatabaseSettings(val vendor: DatabaseVendor, val sqliteFile: Path, val postgres: PostgresSettings) {
    companion object {
        const val PREFIX = "stfuok.database"

        /** Reads the stfuok.database.* keys through [property]; a blank value counts as missing. */
        fun from(property: (String) -> String?, defaultSqliteFile: Path): DatabaseSettings {
            fun value(key: String) = property("$PREFIX.$key")?.takeIf { it.isNotBlank() }?.trim()
            return DatabaseSettings(
                value("vendor")?.let(::vendor) ?: DatabaseVendor.SQLITE,
                value("file")?.let(Path::of) ?: defaultSqliteFile,
                PostgresSettings(
                    host = value("postgresql.host") ?: "localhost",
                    port = value("postgresql.port")?.let(::port) ?: 5432,
                    name = value("postgresql.name") ?: "stfu_ok",
                    user = value("postgresql.user") ?: "stfu_ok",
                    passwordFile = value("postgresql.password-file")?.let(Path::of),
                ),
            )
        }

        private fun vendor(name: String) = DatabaseVendor.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: throw DatabaseStartException(DatabaseProblem.UNKNOWN_VENDOR, listOf(name))

        private fun port(text: String) = text.toIntOrNull()?.takeIf { it in 1..65535 }
            ?: throw DatabaseStartException(DatabaseProblem.INVALID_PORT, listOf(text))
    }
}
