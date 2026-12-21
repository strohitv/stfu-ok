package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import java.sql.ResultSet
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * [TemplateRepository] on the template table and its child tables, each template written in one transaction.
 * Wall-clock values are ISO text (DEC Q68); the domain's suggestion has no zone, so none is stored.
 */
class JdbcTemplateRepository(private val database: Database) : TemplateRepository {
    private val jdbc = database.jdbc
    private val notifications = NotificationRows(jdbc, "template_notification", "template_id")

    override fun add(template: Template): Template = database.inTransaction {
        val keys = GeneratedKeyHolder()
        jdbc.sql(
            """
            INSERT INTO template (account_id, name, title, description, tags, thumbnail_path, category_id, default_language,
                privacy, license, embeddable, public_stats_viewable, notify_subscribers, auto_levels, stabilize, made_for_kids,
                should_publish_at, next_upload_suggestion, add_to_playlist, playlist_id, send_to_playlist_service,
                playlist_service_account_id, playlist_service_playlist_id, playlist_service_playlist_title, expert_mode,
                preparation_script, cleanup_script, extra_jars, mail_receiver, position)
            VALUES (:accountId, :name, :title, :description, :tags, :thumbnailPath, :categoryId, :defaultLanguage,
                :privacy, :license, :embeddable, :publicStatsViewable, :notifySubscribers, :autoLevels, :stabilize, :madeForKids,
                :shouldPublishAt, :nextUploadSuggestion, :addToPlaylist, :playlistId, :sendToPlaylistService,
                :playlistServiceAccountId, :playlistServicePlaylistId, :playlistServicePlaylistTitle, :expertMode,
                :preparationScript, :cleanupScript, :extraJars, :mailReceiver, (SELECT COALESCE(MAX(position), 0) + 1 FROM template))
            """,
        )
            .param("accountId", template.accountId.value)
            .columns(template)
            .update(keys, "id")
        val id = keys.generatedId()
        insertLists(id, template)
        template.copy(id = TemplateId(id))
    }

    override fun update(template: Template): Template? = database.inTransaction {
        val rows = jdbc.sql(
            """
            UPDATE template SET name = :name, title = :title, description = :description, tags = :tags,
                thumbnail_path = :thumbnailPath, category_id = :categoryId, default_language = :defaultLanguage,
                privacy = :privacy, license = :license, embeddable = :embeddable, public_stats_viewable = :publicStatsViewable,
                notify_subscribers = :notifySubscribers, auto_levels = :autoLevels, stabilize = :stabilize,
                made_for_kids = :madeForKids, should_publish_at = :shouldPublishAt, next_upload_suggestion = :nextUploadSuggestion,
                add_to_playlist = :addToPlaylist, playlist_id = :playlistId, send_to_playlist_service = :sendToPlaylistService,
                playlist_service_account_id = :playlistServiceAccountId, playlist_service_playlist_id = :playlistServicePlaylistId,
                playlist_service_playlist_title = :playlistServicePlaylistTitle, expert_mode = :expertMode,
                preparation_script = :preparationScript, cleanup_script = :cleanupScript, extra_jars = :extraJars,
                mail_receiver = :mailReceiver
            WHERE id = :id
            """,
        )
            .param("id", template.id.value)
            .columns(template)
            .update()
        if (rows == 0) return@inTransaction null
        val id = template.id.value
        notifications.delete(id)
        jdbc.sql("DELETE FROM template_publish_time WHERE template_id = ?").param(id).update()
        jdbc.sql("DELETE FROM planned_video_field WHERE planned_video_id IN (SELECT id FROM planned_video WHERE template_id = ?)").param(id).update()
        jdbc.sql("DELETE FROM planned_video WHERE template_id = ?").param(id).update()
        insertLists(id, template)
        find(template.id)
    }

    /** Notifications, publish times and planned videos of the template [id], in their order. */
    private fun insertLists(id: Long, template: Template) {
        notifications.insert(id, template.notifications)
        template.publishTimes.forEachIndexed { position, time ->
            jdbc.sql("INSERT INTO template_publish_time (template_id, position, day_of_week, time_of_day, skip_days) VALUES (?, ?, ?, ?, ?)")
                .params(id, position, time.dayOfWeek.value, time.time.toString(), time.skipDays)
                .update()
        }
        template.plannedVideos.forEachIndexed { position, planned -> insertPlannedVideo(id, position, planned) }
    }

    /** The template's own columns, the same for insert and update. */
    private fun JdbcClient.StatementSpec.columns(template: Template): JdbcClient.StatementSpec = this
        .param("name", template.name)
        .param("title", template.title)
        .param("description", template.description)
        .param("tags", template.tags)
        .param("thumbnailPath", template.thumbnailPath)
        .param("categoryId", template.categoryId)
        .param("defaultLanguage", template.defaultLanguage)
        .param("privacy", template.privacy.name)
        .param("license", template.license.name)
        .param("embeddable", template.embeddable)
        .param("publicStatsViewable", template.publicStatsViewable)
        .param("notifySubscribers", template.notifySubscribers)
        .param("autoLevels", template.autoLevels)
        .param("stabilize", template.stabilize)
        .param("madeForKids", template.madeForKids)
        .param("shouldPublishAt", template.shouldPublishAt)
        .param("nextUploadSuggestion", template.nextUploadSuggestion?.toString())
        .param("addToPlaylist", template.addToPlaylist)
        .param("playlistId", template.playlistId)
        .param("sendToPlaylistService", template.sendToPlaylistService)
        .param("playlistServiceAccountId", template.playlistServiceAccountId)
        .param("playlistServicePlaylistId", template.playlistServicePlaylistId)
        .param("playlistServicePlaylistTitle", template.playlistServicePlaylistTitle)
        .param("expertMode", template.expertMode)
        .param("preparationScript", template.preparationScript)
        .param("cleanupScript", template.cleanupScript)
        .param("extraJars", template.extraJars)
        .param("mailReceiver", template.notifications.mailReceiver)

    private fun insertPlannedVideo(templateId: Long, position: Int, planned: PlannedVideo) {
        val keys = GeneratedKeyHolder()
        jdbc.sql("INSERT INTO planned_video (template_id, position, name) VALUES (?, ?, ?)")
            .params(templateId, position, planned.name)
            .update(keys, "id")
        val id = keys.generatedId()
        planned.fields.entries.forEachIndexed { index, (name, value) ->
            jdbc.sql("INSERT INTO planned_video_field (planned_video_id, position, field_name, field_value) VALUES (?, ?, ?, ?)")
                .params(id, index, name, value)
                .update()
        }
    }

    override fun find(id: TemplateId): Template? = database.inTransaction {
        jdbc.sql("SELECT * FROM template WHERE id = ?").param(id.value).query { rs, _ -> rs.toTemplate() }.optional().orElse(null)
    }

    override fun findByAccount(accountId: AccountId): List<Template> = database.inTransaction {
        jdbc.sql("SELECT * FROM template WHERE account_id = ? ORDER BY position").param(accountId.value).query { rs, _ -> rs.toTemplate() }.list()
    }

    /** One statement, so both places change together; the positions are read first. */
    override fun swapOrder(first: TemplateId, second: TemplateId) {
        val positions = jdbc.sql("SELECT id, position FROM template WHERE id IN (:first, :second)")
            .param("first", first.value)
            .param("second", second.value)
            .query { rs, _ -> rs.getLong("id") to rs.getLong("position") }.list().toMap()
        val a = positions[first.value] ?: return
        val b = positions[second.value] ?: return
        jdbc.sql("UPDATE template SET position = CASE WHEN id = :first THEN :b ELSE :a END WHERE id IN (:first, :second)")
            .param("first", first.value)
            .param("second", second.value)
            .param("a", a)
            .param("b", b)
            .update()
    }

    override fun saveRemovedAt(id: TemplateId, at: java.time.Instant?) {
        jdbc.sql("UPDATE template SET removed_at = :at WHERE id = :id").param("at", at?.toEpochMilli()).param("id", id.value).update()
    }

    /** Child rows go with ON DELETE CASCADE, queue and archive references with ON DELETE SET NULL. */
    override fun delete(id: TemplateId) {
        jdbc.sql("DELETE FROM template WHERE id = ?").param(id.value).update()
    }

    override fun saveNextUploadSuggestion(id: TemplateId, suggestion: LocalDateTime) {
        jdbc.sql("UPDATE template SET next_upload_suggestion = ? WHERE id = ?").params(suggestion.toString(), id.value).update()
    }

    private fun ResultSet.toTemplate(): Template {
        val id = getLong("id")
        return Template(
            id = TemplateId(id),
            accountId = AccountId(getString("account_id")),
            name = getString("name"),
            title = getString("title"),
            description = getString("description"),
            tags = getString("tags"),
            thumbnailPath = getString("thumbnail_path"),
            categoryId = getInt("category_id"),
            defaultLanguage = getString("default_language"),
            privacy = enumOf<Privacy>(getString("privacy")),
            license = enumOf<License>(getString("license")),
            embeddable = getBoolean("embeddable"),
            publicStatsViewable = getBoolean("public_stats_viewable"),
            notifySubscribers = getBoolean("notify_subscribers"),
            autoLevels = getBoolean("auto_levels"),
            stabilize = getBoolean("stabilize"),
            madeForKids = getBoolean("made_for_kids"),
            shouldPublishAt = getBoolean("should_publish_at"),
            publishTimes = publishTimes(id),
            nextUploadSuggestion = getString("next_upload_suggestion")?.let(LocalDateTime::parse),
            addToPlaylist = getBoolean("add_to_playlist"),
            playlistId = getString("playlist_id"),
            sendToPlaylistService = getBoolean("send_to_playlist_service"),
            playlistServiceAccountId = getLong("playlist_service_account_id").takeUnless { wasNull() },
            playlistServicePlaylistId = getString("playlist_service_playlist_id"),
            playlistServicePlaylistTitle = getString("playlist_service_playlist_title"),
            plannedVideos = plannedVideos(id),
            expertMode = getBoolean("expert_mode"),
            preparationScript = getString("preparation_script"),
            cleanupScript = getString("cleanup_script"),
            extraJars = getString("extra_jars"),
            notifications = notifications.read(id, getString("mail_receiver")),
            removedAt = getObject("removed_at")?.let { java.time.Instant.ofEpochMilli(getLong("removed_at")) },
        )
    }

    private fun publishTimes(templateId: Long): List<PublishTime> =
        jdbc.sql("SELECT day_of_week, time_of_day, skip_days FROM template_publish_time WHERE template_id = ? ORDER BY position")
            .param(templateId)
            .query { rs, _ -> PublishTime(DayOfWeek.of(rs.getInt("day_of_week")), LocalTime.parse(rs.getString("time_of_day")), rs.getInt("skip_days")) }
            .list()

    private fun plannedVideos(templateId: Long): List<PlannedVideo> =
        jdbc.sql("SELECT id, name FROM planned_video WHERE template_id = ? ORDER BY position")
            .param(templateId)
            .query { rs, _ -> rs.getLong("id") to rs.getString("name") }
            .list()
            .map { (id, name) -> PlannedVideo(name, fields(id)) }

    private fun fields(plannedVideoId: Long): Map<String, String> =
        jdbc.sql("SELECT field_name, field_value FROM planned_video_field WHERE planned_video_id = ? ORDER BY position")
            .param(plannedVideoId)
            .query { rs, _ -> rs.getString("field_name") to rs.getString("field_value") }
            .list()
            .toMap(LinkedHashMap())
}
