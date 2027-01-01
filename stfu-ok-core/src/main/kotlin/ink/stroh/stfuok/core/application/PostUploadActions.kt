package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.QueueEntry

/**
 * What runs after a successful upload, before the job is archived (ADD 3, DEC Q45): the cleanup script, then
 * the move after upload. Neither fails the job (DEC Q46).
 */
class PostUploadActions(private val sessions: ScriptSessions, private val mover: MoveAfterUpload) {

    /** Runs the actions of [entry]; returns it with its final video path. */
    fun afterSuccess(entry: QueueEntry): QueueEntry {
        if (entry.runsCleanup) sessions.cleanup(entry)
        val target = entry.moveTarget ?: return entry
        return entry.copy(videoFile = mover.move(entry.videoFile, target))
    }
}
