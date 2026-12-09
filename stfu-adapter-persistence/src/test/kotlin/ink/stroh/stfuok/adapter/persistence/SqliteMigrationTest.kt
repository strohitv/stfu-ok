package ink.stroh.stfuok.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "migrations", analysis/08 1.2, DEC Q67-Q70: an empty SQLite file migrates to the latest schema. */
class SqliteMigrationTest {

    @TempDir
    lateinit var directory: Path

    private val dataSource by lazy { TestDatabase.migrated(directory) }
    private val jdbc by lazy { JdbcClient.create(dataSource) }

    @AfterTest
    fun close() = dataSource.close()

    @Test
    fun anEmptyDatabaseGetsEveryTableOfSchemaVersionOne() {
        val tables = jdbc.sql("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name")
            .query(String::class.java).list()

        assertEquals(
            listOf(
                "account", "app_setting", "archive_entry", "flyway_schema_history", "planned_video", "planned_video_field",
                "template", "template_notification", "template_publish_time", "upload_job", "upload_job_done_step",
                "upload_job_notification", "upload_job_tag", "upload_resume", "watch_path", "youtube_category",
                "youtube_language", "youtube_playlist",
            ),
            tables,
        )
    }


    private fun insertAccount(id: String) =
        jdbc.sql("INSERT INTO account (id, title, mail_permission) VALUES (?, ?, FALSE)").params(id, "").update()

    private fun insertTemplate(id: Long, accountId: String) = jdbc.sql(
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
}
