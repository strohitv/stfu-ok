package ink.stroh.stfuok.core.domain

/** Why a job started its upload over instead of resuming it; never a failure (spec/05, DEC Q34f). */
enum class JobNotice {
    RESTARTED_FILE_CHANGED,
    RESTARTED_SESSION_EXPIRED,
}
