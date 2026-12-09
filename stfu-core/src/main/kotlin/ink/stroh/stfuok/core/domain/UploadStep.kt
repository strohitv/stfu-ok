package ink.stroh.stfuok.core.domain

/** The steps of an upload job, in pipeline order (ADD 5, DEC Q33a: the old code's order). */
enum class UploadStep {
    VIDEO,
    THUMBNAIL,
    DETAILS,
    PLAYLIST,

    /** Disabled in version 1 (ADD 5); always skipped. */
    PLAYLIST_SERVICE,
}
