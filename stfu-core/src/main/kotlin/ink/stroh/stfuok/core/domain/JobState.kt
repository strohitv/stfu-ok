package ink.stroh.stfuok.core.domain

/**
 * State of a queue entry: the states of the old app (analysis/04) without
 * the unused Initializing, plus INTERRUPTED for an upload that can resume
 * (spec/05). ERROR is the "needs attention" state (DEC Q22a). Stored and
 * shown: never rename.
 */
enum class JobState {
    NOT_STARTED,
    RUNNING,
    PAUSED,
    BROKE,
    QUOTA_REACHED,
    SUCCESSFUL,
    ERROR,
    CANCELED,
    INTERRUPTED,
}
