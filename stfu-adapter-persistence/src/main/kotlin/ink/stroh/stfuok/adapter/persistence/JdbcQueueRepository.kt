package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import java.sql.ResultSet
import java.time.Instant

/**
 * [QueueRepository] on upload_job and its child tables (spec/11, DEC Q67-Q69). An entry and its children, its
 * resume data included, are written in one transaction. Instants are epoch milliseconds (Q68).
 */
class JdbcQueueRepository(private val database: Database) : QueueRepository {
    private val jdbc = database.jdbc
    private val notifications = NotificationRows(jdbc, "upload_job_notification", "job_id")

    override fun add(entry: QueueEntry): QueueEntry = database.inTransaction {
        val keys = GeneratedKeyHolder()
        jdbc.sql(
            """
            INSERT INTO upload_job (account_id, version, position, $COLUMNS)
            VALUES (:accountId, 1, (SELECT COALESCE(MAX(position), 0) + 1 FROM upload_job), $VALUES)
            """,
        ).bind(entry).param("accountId", entry.accountId.value).update(keys, "id")
        val id = keys.generatedId()
        insertChildren(id, entry)
        val position = jdbc.sql("SELECT position FROM upload_job WHERE id = ?").param(id).query(Long::class.java).single()
        entry.storedPrecision().copy(id = QueueEntryId(id), version = 1, position = position)
    }

    override fun find(id: QueueEntryId): QueueEntry? = database.inTransaction {
        jdbc.sql("$SELECT WHERE id = ?").param(id.value).query { rs, _ -> rs.toEntry() }.optional().orElse(null)
    }

    override fun update(changed: QueueEntry): QueueEntry? = database.inTransaction {
        val assignments = COLUMNS.split(",").map(String::trim).zip(VALUES.split(",").map(String::trim)).joinToString { (column, value) -> "$column = $value" }
        val rows = jdbc.sql("UPDATE upload_job SET version = version + 1, $assignments WHERE id = :id AND version = :version")
            .bind(changed)
            .param("id", changed.id.value)
            .param("version", changed.version)
            .update()
        if (rows == 0) return@inTransaction null
        CHILD_TABLES.forEach { table -> jdbc.sql("DELETE FROM $table WHERE job_id = ?").param(changed.id.value).update() }
        insertChildren(changed.id.value, changed)
        val position = jdbc.sql("SELECT position FROM upload_job WHERE id = ?").param(changed.id.value).query(Long::class.java).single()
        changed.storedPrecision().copy(version = changed.version + 1, position = position)
    }

    override fun remove(id: QueueEntryId) {
        jdbc.sql("DELETE FROM upload_job WHERE id = ?").param(id.value).update()
    }

    override fun neighbour(id: QueueEntryId, up: Boolean): QueueEntry? = database.inTransaction {
        val (comparison, direction) = if (up) "<" to "DESC" else ">" to "ASC"
        jdbc.sql("$SELECT WHERE position $comparison (SELECT position FROM upload_job WHERE id = ?) ORDER BY position $direction LIMIT 1")
            .param(id.value)
            .query { rs, _ -> rs.toEntry() }
            .optional().orElse(null)
    }

    override fun swapOrder(first: QueueEntry, second: QueueEntry): Pair<QueueEntry, QueueEntry>? = database.inTransaction {
        val current = jdbc.sql("SELECT COUNT(*) FROM upload_job WHERE (id = :first AND version = :firstVersion) OR (id = :second AND version = :secondVersion)")
            .param("first", first.id.value)
            .param("firstVersion", first.version)
            .param("second", second.id.value)
            .param("secondVersion", second.version)
            .query(Int::class.java).single()
        if (current != 2) return@inTransaction null
        val swapped = first.copy(version = first.version + 1, position = second.position) to
            second.copy(version = second.version + 1, position = first.position)
        swapped.toList().forEach { entry ->
            jdbc.sql("UPDATE upload_job SET version = :version, position = :position WHERE id = :id")
                .param("version", entry.version)
                .param("position", entry.position)
                .param("id", entry.id.value)
                .update()
        }
        swapped
    }

    override fun findByVideoFile(videoFile: String): QueueEntry? = database.inTransaction {
        jdbc.sql("$SELECT WHERE video_file = ? ORDER BY id LIMIT 1").param(videoFile).query { rs, _ -> rs.toEntry() }.optional().orElse(null)
    }

    override fun query(filter: QueueFilter, page: PageRequest): Page<QueueEntry> = database.inTransaction {
        val conditions = buildList {
            if (filter.accountId != null) add("account_id = :accountId")
            if (filter.states.isNotEmpty()) add("state IN (:states)")
        }
        val where = if (conditions.isEmpty()) "" else conditions.joinToString(" AND ", prefix = " WHERE ")
        fun JdbcClient.StatementSpec.filtered() = apply {
            filter.accountId?.let { param("accountId", it.value) }
            if (filter.states.isNotEmpty()) param("states", filter.states.map { it.name })
        }
        val total = jdbc.sql("SELECT COUNT(*) FROM upload_job$where").filtered().query(Int::class.java).single()
        val items = jdbc.sql("$SELECT$where ORDER BY position, id LIMIT :limit OFFSET :offset")
            .filtered()
            .param("limit", page.limit)
            .param("offset", page.offset)
            .query { rs, _ -> rs.toEntry() }
            .list()
        Page(items, total)
    }

    override fun findVideoFiles(videoFiles: Collection<String>, caseSensitive: Boolean): Set<String> =
        storedVideoFiles(jdbc, "upload_job", videoFiles, caseSensitive)

    private fun JdbcClient.StatementSpec.bind(entry: QueueEntry): JdbcClient.StatementSpec {
        val details = entry.details
        return param("templateId", entry.templateId?.value)
            .param("videoFile", entry.videoFile)
            .param("videoFileKey", entry.videoFile.lowercase())
            .param("state", entry.state.name)
            .param("skipped", entry.skipped)
            .param("videoId", entry.videoId)
            .param("error", entry.error?.name)
            .param("notice", entry.notice?.name)
            .param("retryAt", entry.retryAt?.toEpochMilli())
            .param("playlistServiceTaskId", entry.playlistServiceTaskId)
            .param("moveTarget", entry.moveTarget)
            .param("runsCleanup", entry.runsCleanup)
            .param("uploadStarted", entry.uploadStarted)
            .param("mailReceiver", entry.notifications.mailReceiver)
            .param("title", details.title)
            .param("description", details.description)
            .param("category", details.category)
            .param("language", details.language)
            .param("license", details.license?.name)
            .param("privacy", details.privacy?.name)
            .param("publishAt", details.publishAt?.toEpochMilli())
            .param("embeddable", details.embeddable)
            .param("publicStats", details.publicStats)
            .param("thumbnail", details.thumbnail)
            .param("playlistId", details.playlistId)
            .param("playlistViaService", details.playlistViaService)
            .param("notifySubscribers", details.notifySubscribers)
            .param("autoLevels", details.autoLevels)
            .param("stabilize", details.stabilize)
            .param("madeForKids", details.madeForKids)
    }

    /** The entry as it comes back: its times keep milliseconds (DEC Q68). */
    private fun QueueEntry.storedPrecision() = copy(
        resumeData = resumeData?.let { it.copy(fileModified = it.fileModified.storedPrecision(), updatedAt = it.updatedAt.storedPrecision()) },
        details = details.copy(publishAt = details.publishAt?.storedPrecision()),
        retryAt = retryAt?.storedPrecision(),
    )

    private fun insertChildren(id: Long, entry: QueueEntry) {
        entry.details.tags.forEachIndexed { position, tag ->
            jdbc.sql("INSERT INTO upload_job_tag (job_id, position, tag) VALUES (?, ?, ?)").params(id, position, tag).update()
        }
        notifications.insert(id, entry.notifications)
        entry.doneSteps.forEach { step ->
            jdbc.sql("INSERT INTO upload_job_done_step (job_id, step) VALUES (?, ?)").params(id, step.name).update()
        }
        entry.changedDetails.forEach { field ->
            jdbc.sql("INSERT INTO upload_job_changed_detail (job_id, field) VALUES (?, ?)").params(id, field.name).update()
        }
        entry.resumeData?.let { insertResume(id, it) }
    }

    private fun insertResume(id: Long, resume: ResumeData) {
        jdbc.sql(
            """
            INSERT INTO upload_resume (job_id, resume_handle, confirmed_bytes, file_size, file_modified, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
        ).params(id, resume.resumeHandle, resume.confirmedBytes, resume.fileSize, resume.fileModified.toEpochMilli(), resume.updatedAt.toEpochMilli())
            .update()
    }

    /** Only the table upload_resume; the job row and its version stay (DEC Q252). */
    override fun saveResumeData(id: QueueEntryId, resumeData: ResumeData?) = database.inTransaction {
        val exists = jdbc.sql("SELECT COUNT(*) FROM upload_job WHERE id = ?").param(id.value).query(Long::class.java).single() > 0
        if (exists) {
            jdbc.sql("DELETE FROM upload_resume WHERE job_id = ?").param(id.value).update()
            resumeData?.let { insertResume(id.value, it) }
        }
    }

    private fun ResultSet.toEntry(): QueueEntry {
        val id = getLong("id")
        return QueueEntry(
            accountId = AccountId(getString("account_id")),
            templateId = getLong("template_id").takeUnless { wasNull() }?.let(::TemplateId),
            videoFile = getString("video_file"),
            state = enumOf<JobState>(getString("state")),
            skipped = getBoolean("skipped"),
            resumeData = resumeData(id),
            id = QueueEntryId(id),
            version = getLong("version"),
            position = getLong("position"),
            details = VideoDetails(
                title = getString("title"),
                description = getString("description"),
                tags = tags(id),
                category = getString("category"),
                language = getString("language"),
                license = getString("license")?.let { enumOf<License>(it) },
                privacy = getString("privacy")?.let { enumOf<Privacy>(it) },
                publishAt = getLong("publish_at").takeUnless { wasNull() }?.let(Instant::ofEpochMilli),
                embeddable = getBoolean("embeddable").takeUnless { wasNull() },
                publicStats = getBoolean("public_stats").takeUnless { wasNull() },
                thumbnail = getString("thumbnail"),
                playlistId = getString("playlist_id"),
                playlistViaService = getBoolean("playlist_via_service"),
                notifySubscribers = getBoolean("notify_subscribers"),
                autoLevels = getBoolean("auto_levels"),
                stabilize = getBoolean("stabilize"),
                madeForKids = getBoolean("made_for_kids"),
            ),
            videoId = getString("video_id"),
            error = getString("error")?.let { enumOf<JobError>(it) },
            doneSteps = jdbc.sql("SELECT step FROM upload_job_done_step WHERE job_id = ?").param(id)
                .query { rs, _ -> enumOf<UploadStep>(rs.getString("step")) }.set(),
            notice = getString("notice")?.let { enumOf<JobNotice>(it) },
            retryAt = getLong("retry_at").takeUnless { wasNull() }?.let(Instant::ofEpochMilli),
            playlistServiceTaskId = getLong("playlist_service_task_id").takeUnless { wasNull() },
            moveTarget = getString("move_target"),
            runsCleanup = getBoolean("runs_cleanup"),
            notifications = notifications.read(id, getString("mail_receiver")),
            uploadStarted = getBoolean("upload_started"),
            changedDetails = jdbc.sql("SELECT field FROM upload_job_changed_detail WHERE job_id = ?").param(id)
                .query { rs, _ -> enumOf<DetailField>(rs.getString("field")) }.set(),
        )
    }

    private fun tags(id: Long): List<String> =
        jdbc.sql("SELECT tag FROM upload_job_tag WHERE job_id = ? ORDER BY position").param(id).query { rs, _ -> rs.getString("tag") }.list()

    private fun resumeData(id: Long): ResumeData? =
        jdbc.sql("SELECT resume_handle, confirmed_bytes, file_size, file_modified, updated_at FROM upload_resume WHERE job_id = ?")
            .param(id)
            .query { rs, _ ->
                ResumeData(
                    rs.getString("resume_handle"),
                    rs.getLong("confirmed_bytes"),
                    rs.getLong("file_size"),
                    Instant.ofEpochMilli(rs.getLong("file_modified")),
                    Instant.ofEpochMilli(rs.getLong("updated_at")),
                )
            }
            .optional().orElse(null)

    private companion object {
        const val COLUMNS = "template_id, video_file, video_file_key, state, skipped, video_id, error, notice, move_target, " +
            "runs_cleanup, upload_started, mail_receiver, title, description, category, language, license, privacy, " +
            "publish_at, embeddable, public_stats, thumbnail, playlist_id, notify_subscribers, auto_levels, stabilize, made_for_kids, retry_at, " +
            "playlist_via_service, playlist_service_task_id"
        const val VALUES = ":templateId, :videoFile, :videoFileKey, :state, :skipped, :videoId, :error, :notice, :moveTarget, " +
            ":runsCleanup, :uploadStarted, :mailReceiver, :title, :description, :category, :language, :license, :privacy, " +
            ":publishAt, :embeddable, :publicStats, :thumbnail, :playlistId, :notifySubscribers, :autoLevels, :stabilize, :madeForKids, :retryAt, " +
            ":playlistViaService, :playlistServiceTaskId"
        const val SELECT = "SELECT id, account_id, version, position, $COLUMNS FROM upload_job"
        val CHILD_TABLES = listOf("upload_job_tag", "upload_job_notification", "upload_job_done_step", "upload_job_changed_detail", "upload_resume")
    }
}
