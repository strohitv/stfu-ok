package ink.stroh.stfuok.core.domain

/**
 * A change the file watcher reports below a watched directory (spec/07).
 * Overflow and an unavailable source are handled with the safety rescan (C6).
 */
sealed interface FileChange {
    data class Created(val path: String) : FileChange
    data class Modified(val path: String) : FileChange
    data class Deleted(val path: String) : FileChange
    data class Moved(val from: String, val to: String) : FileChange
}
