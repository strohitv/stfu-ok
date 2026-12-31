package ink.stroh.stfuok.core.domain

/** The four events a video can be notified about (ADD 7, analysis/07 1.2). */
enum class NotificationEvent { VIDEO_FOUND, UPLOAD_STARTED, UPLOAD_FINISHED, UPLOAD_FAILED }

/**
 * Which events go out as desktop notification and as mail, and to whom (ADD 7, analysis/07 1.1); set per
 * template and copied to a video when it is queued (DEC Q49).
 */
data class NotificationSettings(
    /** Old default: finished and failed (analysis/07 1.1). */
    val desktop: Set<NotificationEvent> = setOf(NotificationEvent.UPLOAD_FINISHED, NotificationEvent.UPLOAD_FAILED),
    val mail: Set<NotificationEvent> = emptySet(),
    val mailReceiver: String = "",
)
