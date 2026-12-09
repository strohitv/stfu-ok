package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.testkit.TestAccounts
import org.flywaydb.core.Flyway
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path

/** A migrated SQLite file in [directory] for one test. */
object TestDatabase {
    const val SQLITE_LOCATION = "classpath:db/migration/sqlite"

    fun migrated(directory: Path, name: String = "stfu.db"): HikariDataSource {
        val dataSource = SqliteDataSource.create(directory.resolve(name))
        Flyway.configure().dataSource(dataSource).locations(SQLITE_LOCATION).load().migrate()
        return dataSource
    }

    /** The accounts and the template the contracts refer to, for the foreign keys. */
    fun seeded(directory: Path): HikariDataSource {
        val dataSource = migrated(directory)
        val accounts = JdbcAccountRepository(JdbcClient.create(dataSource))
        listOf(TestAccounts.A, TestAccounts.B).forEach(accounts::save)
        JdbcClient.create(dataSource).sql(
            """
            INSERT INTO template (id, account_id, name, title, description, tags, thumbnail_path, category_id,
                default_language, privacy, license, embeddable, public_stats_viewable, notify_subscribers, auto_levels,
                stabilize, should_publish_at, add_to_playlist, send_to_playlist_service, playlist_service_playlist_id,
                playlist_service_playlist_title, expert_mode, preparation_script, cleanup_script, extra_jars, mail_receiver)
            VALUES (1, ?, '', '', '', '', '', 20, 'de', 'PRIVATE', 'YOUTUBE', TRUE, FALSE, TRUE, FALSE, FALSE, FALSE,
                FALSE, FALSE, '', '', FALSE, '', '', '', '')
            """,
        ).param(TestAccounts.A.id.value).update()
        return dataSource
    }
}
