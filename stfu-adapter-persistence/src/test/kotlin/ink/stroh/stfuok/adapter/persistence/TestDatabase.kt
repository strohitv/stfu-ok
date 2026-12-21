package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.SqliteDataSource
import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.testkit.TestAccounts
import org.flywaydb.core.Flyway
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path
import javax.sql.DataSource

/** A migrated SQLite file in [directory] for one test. */
object TestDatabase {
    const val SQLITE_LOCATION = "classpath:db/migration/sqlite"

    fun migrated(directory: Path, name: String = "stfu.db"): HikariDataSource {
        val dataSource = SqliteDataSource.create(directory.resolve(name))
        Flyway.configure().dataSource(dataSource).locations(SQLITE_LOCATION).load().migrate()
        return dataSource
    }

    /** The accounts and the template (id 1, generated, so every vendor numbers on from there) the contracts refer to. */
    fun seed(dataSource: DataSource) {
        val accounts = JdbcAccountRepository(JdbcClient.create(dataSource))
        listOf(TestAccounts.A, TestAccounts.B).forEach(accounts::save)
        JdbcClient.create(dataSource).sql(
            """
            INSERT INTO template (account_id, name, title, description, tags, thumbnail_path, category_id,
                default_language, privacy, license, embeddable, public_stats_viewable, notify_subscribers, auto_levels,
                stabilize, should_publish_at, add_to_playlist, send_to_playlist_service, playlist_service_playlist_id,
                playlist_service_playlist_title, expert_mode, preparation_script, cleanup_script, extra_jars, mail_receiver)
            VALUES (?, '', '', '', '', '', 20, 'de', 'PRIVATE', 'YOUTUBE', TRUE, FALSE, TRUE, FALSE, FALSE, FALSE,
                FALSE, FALSE, '', '', FALSE, '', '', '', '')
            """,
        ).param(TestAccounts.A.id.value).update()
        check(JdbcClient.create(dataSource).sql("SELECT id FROM template").query(Long::class.java).single() == 1L) { "the seeded template must get id 1" }
    }
}
