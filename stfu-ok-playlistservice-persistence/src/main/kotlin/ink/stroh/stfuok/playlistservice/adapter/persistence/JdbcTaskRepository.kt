package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskError
import ink.stroh.stfuok.playlistservice.core.domain.TaskErrorCode
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import org.springframework.jdbc.support.GeneratedKeyHolder
import java.sql.ResultSet
import java.time.Instant

/**
 * The tasks in the service's database (PS3 P6): instants as epoch milliseconds, state and error code as TEXT by
 * name; listed in the order they were added.
 */
class JdbcTaskRepository(database: Database) : TaskRepository {

    private val jdbc = database.jdbc

    override fun add(task: PlaylistTask): PlaylistTask {
        val keys = GeneratedKeyHolder()
        jdbc.sql("INSERT INTO task (channel_id, $COLUMNS) VALUES (?, $PLACEHOLDERS)")
            .params(listOf(task.channel.value) + values(task))
            .update(keys, "id")
        return task.copy(id = TaskId(keys.key!!.toLong()))
    }

    override fun update(task: PlaylistTask) {
        jdbc.sql("UPDATE task SET channel_id = ?, ${COLUMNS.split(", ").joinToString(", ") { "$it = ?" }} WHERE id = ?")
            .params(listOf(task.channel.value) + values(task) + task.id.value)
            .update()
    }

    override fun find(id: TaskId): PlaylistTask? =
        jdbc.sql("$SELECT WHERE id = ?").param(id.value).query(::task).optional().orElse(null)

    override fun list(): List<PlaylistTask> = jdbc.sql("$SELECT ORDER BY id").query(::task).list()

    override fun delete(id: TaskId) {
        jdbc.sql("DELETE FROM task WHERE id = ?").param(id.value).update()
    }

    override fun deleteByChannel(channel: ChannelId) {
        jdbc.sql("DELETE FROM task WHERE channel_id = ?").param(channel.value).update()
    }

    private fun values(task: PlaylistTask): List<Any?> = listOf(
        task.videoId,
        task.playlistId,
        task.dueAt.toEpochMilli(),
        task.state.name,
        task.attempts,
        task.version,
        task.changedAt.toEpochMilli(),
        task.videoTitle,
        task.playlistTitle,
        task.lastError?.code?.name,
        task.lastError?.detail,
        task.notPublicSince?.toEpochMilli(),
        task.temporaryFailures,
        task.failingSince?.toEpochMilli(),
    )

    private fun task(row: ResultSet, @Suppress("UNUSED_PARAMETER") number: Int) = PlaylistTask(
        id = TaskId(row.getLong("id")),
        channel = ChannelId(row.getLong("channel_id")),
        videoId = row.getString("video_id"),
        playlistId = row.getString("playlist_id"),
        dueAt = Instant.ofEpochMilli(row.getLong("due_at")),
        state = row.enumValue<TaskState>("state"),
        attempts = row.getInt("attempts"),
        version = row.getLong("version"),
        changedAt = Instant.ofEpochMilli(row.getLong("changed_at")),
        videoTitle = row.getString("video_title"),
        playlistTitle = row.getString("playlist_title"),
        lastError = row.getString("last_error_code")?.let { TaskError(row.enumValue<TaskErrorCode>("last_error_code"), row.getString("last_error_detail")) },
        notPublicSince = row.instantOrNull("not_public_since"),
        temporaryFailures = row.getInt("temporary_failures"),
        failingSince = row.instantOrNull("failing_since"),
    )

    /** DEC Q69: enums are stored by name; an unknown name is rejected, naming the column and the task. */
    private inline fun <reified E : Enum<E>> ResultSet.enumValue(column: String): E {
        val name = getString(column)
        return enumValues<E>().firstOrNull { it.name == name }
            ?: throw IllegalStateException("Unknown value '$name' in task.$column of task ${getLong("id")}")
    }

    private fun ResultSet.instantOrNull(column: String): Instant? = getLong(column).let { if (wasNull()) null else Instant.ofEpochMilli(it) }

    private companion object {
        const val COLUMNS = "video_id, playlist_id, due_at, state, attempts, version, changed_at, video_title, playlist_title, " +
            "last_error_code, last_error_detail, not_public_since, temporary_failures, failing_since"
        val PLACEHOLDERS = COLUMNS.split(", ").joinToString(", ") { "?" }
        val SELECT = "SELECT id, channel_id, $COLUMNS FROM task"
    }
}
