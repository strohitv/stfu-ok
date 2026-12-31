package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database

/**
 * The app_setting table (analysis/08 1.2, DEC Q77): one text value per key; a settings group is the keys below its
 * prefix, for example "updater.showReleaseNotes". A missing value is an empty text.
 */
internal class AppSettings(private val database: Database) {

    /** The stored values of the group [prefix], by the key without the prefix. */
    fun read(prefix: String): Map<String, String> =
        database.jdbc.sql("SELECT setting_key, setting_value FROM app_setting")
            .query { rs, _ -> rs.getString(1) to rs.getString(2) }.list()
            .filter { (key, _) -> key.startsWith("$prefix.") }
            .associate { (key, value) -> key.removePrefix("$prefix.") to value }

    /** Stores every value of the group [prefix] in one transaction. */
    fun write(prefix: String, values: Map<String, String>) = database.inTransaction {
        values.forEach { (key, value) ->
            database.jdbc.sql(
                """
                INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)
                ON CONFLICT (setting_key) DO UPDATE SET setting_value = excluded.setting_value
                """,
            ).params("$prefix.$key", value).update()
        }
    }
}
