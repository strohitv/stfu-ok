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
}
