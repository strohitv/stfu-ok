package ink.stroh.stfuok.adapter.persistence

import java.nio.file.Path

/** spec/11 "database selection", DEC Q75: SQLite is the default, PostgreSQL the alternative. */
enum class DatabaseVendor { SQLITE, POSTGRESQL }

data class PostgresSettings(val host: String, val port: Int, val name: String, val user: String, val passwordFile: Path?)

/** Where the database of this run lives; read once at startup, a change needs a restart. */
data class DatabaseSettings(val vendor: DatabaseVendor, val sqliteFile: Path, val postgres: PostgresSettings) {
    companion object {
        fun from(property: (String) -> String?, defaultSqliteFile: Path): DatabaseSettings = DatabaseSettings(
            DatabaseVendor.SQLITE,
            defaultSqliteFile,
            PostgresSettings(host = "localhost", port = 5432, name = "stfu_ok", user = "stfu_ok", passwordFile = null),
        )
    }
}
