package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.TaskJson
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** PS7a P7 (DEC Q287): one line of the table "Aufgaben", its cells as text. */
data class TaskRow(
    val task: TaskJson,
    val video: String,
    val playlist: String,
    val time: String,
    val state: String,
    val attempts: String,
    val lastError: String,
) {
    fun cells() = listOf(video, playlist, time, state, attempts, lastError)

    companion object {
        private val TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

        fun of(task: TaskJson, texts: WindowTexts, zone: ZoneId): TaskRow {
            val errors = ErrorTexts(texts)
            return TaskRow(
                task = task,
                video = task.videoTitle ?: task.videoId,
                playlist = task.playlistTitle ?: task.playlistId,
                time = TIME.withZone(zone).format(task.dueAt),
                state = texts.text(if (texts.bundle.containsKey("task.state.${task.state}")) "task.state.${task.state}" else "task.state.unknown", task.state),
                attempts = task.attempts.toString(),
                lastError = task.lastError?.let { errors.taskError(it.code, it.detail) }.orEmpty(),
            )
        }
    }
}
