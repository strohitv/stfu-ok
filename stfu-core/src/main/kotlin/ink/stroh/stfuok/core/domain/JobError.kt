package ink.stroh.stfuok.core.domain

/** Why a job is in the ERROR state (DEC Q22a, Q33g). Stable: never rename. */
enum class JobError {
    /** The attempts of a step are used up (failures and quota waits). */
    UPLOAD_FAILED,

    /** The account's authorization failed; not retried. */
    AUTHORIZATION_FAILED,

    /** The video file was missing when it was the job's turn (DEC Q48); retried by the user once it is back. */
    VIDEO_FILE_MISSING,

    /** The thumbnail failed the check or YouTube refused it (DEC Q104); not retried, the video is already uploaded. */
    THUMBNAIL_REJECTED,

    /** PS8 P5: the template sends the playlist to the playlist service, but stfu-ok has no connection to one. */
    PLAYLIST_SERVICE_NOT_SET_UP,

    /** PS8 P5 (DEC Q281): the account's channel is not linked in the playlist service. */
    PLAYLIST_SERVICE_CHANNEL_MISSING,
}
