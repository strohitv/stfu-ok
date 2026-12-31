package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * spec/11 "migrations", analysis/08 1.2, DEC Q67-Q70: an empty database migrates to the latest schema, the same
 * logical schema on every vendor.
 */
abstract class MigrationContract {

    /** An empty database, migrated with the vendor's folder. */
    protected abstract fun migratedDatabase(): HikariDataSource

    /** A new, empty database that is not migrated yet. */
    protected abstract fun emptyDatabase(): HikariDataSource

    /** The vendor's migration folder. */
    protected abstract val location: String

    /** The names of the tables in the database, sorted. */
    protected abstract fun tableNames(jdbc: JdbcClient): List<String?>

    private val dataSource by lazy { migratedDatabase() }
    private val jdbc by lazy { JdbcClient.create(dataSource) }

    @AfterTest
    fun close() = dataSource.close()

    @Test
    fun anEmptyDatabaseGetsEveryTableOfSchemaVersionOne() {
        val tables = tableNames(jdbc)

        assertEquals(
            listOf(
                "account", "app_setting", "archive_entry", "flyway_schema_history", "planned_video", "planned_video_field",
                "template", "template_notification", "template_publish_time", "upload_job", "upload_job_changed_detail", "upload_job_done_step",
                "upload_job_notification", "upload_job_tag", "upload_resume", "watch_path", "youtube_category",
                "youtube_language", "youtube_playlist",
            ),
            tables,
        )
    }


    private fun insertAccount(id: String) =
        jdbc.sql("INSERT INTO account (id, title, mail_permission) VALUES (?, ?, FALSE)").params(id, "").update()

    private fun insertTemplate(id: Long, accountId: String, client: JdbcClient = jdbc) = client.sql(
        """
        INSERT INTO template (id, account_id, name, title, description, tags, thumbnail_path, category_id, default_language,
            privacy, license, embeddable, public_stats_viewable, notify_subscribers, auto_levels, stabilize, should_publish_at,
            add_to_playlist, playlist_via_service, expert_mode, preparation_script, cleanup_script, extra_jars, mail_receiver)
        VALUES (?, ?, '', '', '', '', '', 20, 'de', 'PRIVATE', 'YOUTUBE', TRUE, FALSE, TRUE, FALSE, FALSE, FALSE,
            FALSE, FALSE, FALSE, '', '', '', '')
        """,
    ).params(id, accountId).update()

    /** A template as schema versions before 14 store it (with the old playlist service columns). */
    private fun insertOldTemplate(id: Long, accountId: String, client: JdbcClient) = client.sql(
        """
        INSERT INTO template (id, account_id, name, title, description, tags, thumbnail_path, category_id, default_language,
            privacy, license, embeddable, public_stats_viewable, notify_subscribers, auto_levels, stabilize, should_publish_at,
            add_to_playlist, send_to_playlist_service, playlist_service_playlist_id, playlist_service_playlist_title,
            expert_mode, preparation_script, cleanup_script, extra_jars, mail_receiver)
        VALUES (?, ?, '', '', '', '', '', 20, 'de', 'PRIVATE', 'YOUTUBE', TRUE, FALSE, TRUE, FALSE, FALSE, FALSE,
            FALSE, FALSE, '', '', FALSE, '', '', '', '')
        """,
    ).params(id, accountId).update()

    private fun insertWatchPath(accountId: String, directory: String) = runCatching {
        jdbc.sql(
            """
            INSERT INTO watch_path (account_id, template_id, directory, filter_patterns, search_recursively, include_hidden,
                inactive, search_order, move_after_upload)
            VALUES (?, 1, ?, '*.mp4', FALSE, FALSE, FALSE, 'NAME_ASCENDING', FALSE)
            """,
        ).params(accountId, directory).update()
    }.isSuccess

    /** spec/06 rule 5: foreign keys are enforced; a directory is unique per account, not across accounts. */
    @Test
    fun foreignKeysAreEnforcedAndADirectoryIsUniquePerAccount() {
        insertAccount("a")
        insertAccount("b")
        insertTemplate(1, "a")

        val results = listOf(
            insertWatchPath("a", "/videos"),
            insertWatchPath("a", "/videos"),
            insertWatchPath("b", "/videos"),
            insertWatchPath("unknown", "/other"),
        )

        assertEquals(listOf(true, false, true, false), results)
    }

    /** DEC N1: migration 6 keeps the queue order of an older database, the order of the ids. */
    @Test
    fun migrationSixKeepsTheQueueOrderOfAnOlderDatabase() {
        emptyDatabase().use { old ->
            Flyway.configure().dataSource(old).locations(location).target("5").load().migrate()
            val jdbc = JdbcClient.create(old)
            jdbc.sql("INSERT INTO account (id, title, mail_permission) VALUES ('a', '', FALSE)").update()
            listOf(7L, 3L, 5L).forEach { id ->
                jdbc.sql(
                    """
                    INSERT INTO upload_job (id, account_id, version, video_file, video_file_key, state, skipped, runs_cleanup,
                        upload_started, mail_receiver, title, description)
                    VALUES (?, 'a', 1, ?, ?, 'NOT_STARTED', FALSE, TRUE, FALSE, '', '', '')
                    """,
                ).params(id, "/videos/$id.mp4", "/videos/$id.mp4").update()
            }

            Flyway.configure().dataSource(old).locations(location).load().migrate()

            val order = jdbc.sql("SELECT id, position FROM upload_job ORDER BY position").query { rs, _ -> rs.getLong("id") to rs.getLong("position") }.list()
            assertEquals(listOf(3L to 3L, 5L to 5L, 7L to 7L), order)
        }
    }

    /** DEC Q157: migration 7 keeps the watch path order of an older database, the order of the ids. */
    @Test
    fun migrationSevenKeepsTheWatchPathOrderOfAnOlderDatabase() {
        emptyDatabase().use { old ->
            Flyway.configure().dataSource(old).locations(location).target("6").load().migrate()
            val jdbc = JdbcClient.create(old)
            jdbc.sql("INSERT INTO account (id, title, mail_permission) VALUES ('a', '', FALSE)").update()
            insertOldTemplate(1, "a", jdbc)
            listOf(7L, 3L, 5L).forEach { id ->
                jdbc.sql(
                    """
                    INSERT INTO watch_path (id, account_id, template_id, directory, filter_patterns, search_recursively,
                        include_hidden, inactive, search_order, move_after_upload)
                    VALUES (?, 'a', 1, ?, '*.mp4', FALSE, FALSE, FALSE, 'NAME_ASCENDING', FALSE)
                    """,
                ).params(id, "/videos/$id").update()
            }

            Flyway.configure().dataSource(old).locations(location).load().migrate()

            val order = jdbc.sql("SELECT id, position FROM watch_path ORDER BY position").query { rs, _ -> rs.getLong("id") to rs.getLong("position") }.list()
            assertEquals(listOf(3L to 3L, 5L to 5L, 7L to 7L), order)
        }
    }

    /** DEC Q167: migration 10 keeps the template order of an older database, the order of the ids. */
    @Test
    fun migrationTenKeepsTheTemplateOrderOfAnOlderDatabase() {
        emptyDatabase().use { old ->
            Flyway.configure().dataSource(old).locations(location).target("9").load().migrate()
            val jdbc = JdbcClient.create(old)
            jdbc.sql("INSERT INTO account (id, title, mail_permission) VALUES ('a', '', FALSE)").update()
            listOf(7L, 3L, 5L).forEach { insertOldTemplate(it, "a", jdbc) }

            Flyway.configure().dataSource(old).locations(location).load().migrate()

            val order = jdbc.sql("SELECT id, position FROM template ORDER BY position").query { rs, _ -> rs.getLong("id") to rs.getLong("position") }.list()
            assertEquals(listOf(3L to 3L, 5L to 5L, 7L to 7L), order)
        }
    }

    /** PS8 P2: migration 14 keeps every template, its route, and drops the old separate service playlist and account. */
    @Test
    fun migrationFourteenKeepsTheTemplatesAndDropsTheOldPlaylistServiceColumns() {
        emptyDatabase().use { old ->
            Flyway.configure().dataSource(old).locations(location).target("13").load().migrate()
            val jdbc = JdbcClient.create(old)
            jdbc.sql("INSERT INTO account (id, title, mail_permission) VALUES ('a', '', FALSE)").update()
            insertOldTemplate(1, "a", jdbc)

            Flyway.configure().dataSource(old).locations(location).load().migrate()

            val columns = jdbc.sql("SELECT * FROM template").query { rs, _ -> (1..rs.metaData.columnCount).map { rs.metaData.getColumnName(it).lowercase() } }.list().single()
            assertEquals(listOf(1L), jdbc.sql("SELECT id FROM template").query(Long::class.java).list())
            assertEquals(true, "playlist_via_service" in columns, "$columns")
            assertEquals(emptyList(), columns.filter { it.startsWith("playlist_service") || it == "send_to_playlist_service" })
        }
    }

    /** CS3 P3: migration 16 gives every existing template Legacy C# Support switched off. */
    @Test
    fun migrationSixteenSwitchesLegacyCSharpSupportOffForEveryTemplate() {
        emptyDatabase().use { old ->
            Flyway.configure().dataSource(old).locations(location).target("15").load().migrate()
            val jdbc = JdbcClient.create(old)
            jdbc.sql("INSERT INTO account (id, title, mail_permission) VALUES ('a', '', FALSE)").update()
            insertTemplate(1, "a", jdbc)

            Flyway.configure().dataSource(old).locations(location).load().migrate()

            assertEquals(listOf(false), jdbc.sql("SELECT legacy_csharp FROM template").query(Boolean::class.java).list())
        }
    }

    /** PS7b P2: migration 13 removes the settings of the old playlist service (host, port, user) and keeps the rest. */
    @Test
    fun migrationThirteenRemovesTheOldPlaylistServiceSettings() {
        emptyDatabase().use { old ->
            Flyway.configure().dataSource(old).locations(location).target("12").load().migrate()
            val jdbc = JdbcClient.create(old)
            listOf("playlistService.host", "playlistService.port", "playlistService.user", "playlistService.enabled", "ui.language")
                .forEach { key -> jdbc.sql("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, 'x')").params(key).update() }

            Flyway.configure().dataSource(old).locations(location).load().migrate()

            val keys = jdbc.sql("SELECT setting_key FROM app_setting ORDER BY setting_key").query(String::class.java).list()
            assertEquals(listOf("playlistService.enabled", "ui.language"), keys)
        }
    }
}
