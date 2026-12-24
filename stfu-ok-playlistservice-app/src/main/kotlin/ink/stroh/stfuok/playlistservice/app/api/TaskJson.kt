package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.TaskErrorJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask

/** PS5 P11, test 22: the wire form of a core task with every field the core keeps. */
fun PlaylistTask.toJson() = TaskJson(
    id = id.value,
    channel = channel.value,
    videoId = videoId,
    playlistId = playlistId,
    dueAt = dueAt,
    state = state.name,
    attempts = attempts,
    version = version,
    changedAt = changedAt,
    videoTitle = videoTitle,
    playlistTitle = playlistTitle,
    lastError = lastError?.let { TaskErrorJson(it.code.name, it.detail) },
    notPublicSince = notPublicSince,
    temporaryFailures = temporaryFailures,
    failingSince = failingSince,
)
