package ink.stroh.stfuok.core.domain

/** Explicit commands of the queue (spec/09 rule 4). Stable: never rename. */
enum class QueueCommand {
    PAUSE,
    CONTINUE,
    CANCEL,
    RETRY,
    SKIP,
    UNSKIP,
    RESET,
}
