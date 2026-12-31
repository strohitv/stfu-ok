package ink.stroh.stfuok.core.domain

/** How a watched directory is monitored during a run (spec/07 Fallback, DEC Q31). */
enum class DirectoryMode {
    /** Native change notifications. */
    NATIVE,

    /** Scanned every polling interval, because native watching is not possible. */
    POLLING,

    /** Missing or unreadable; probed every polling interval. */
    UNAVAILABLE,
}
