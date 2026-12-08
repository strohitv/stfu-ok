package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.FileEntry

/** Outbound port: read-only view of the file system for the AutoUploader scan. */
interface FileSystemPort {
    /** The entry at [path], or null if nothing exists there. */
    fun stat(path: String): FileEntry?

    /** The direct children of [directory], in no particular order. */
    fun list(directory: String): DirectoryListing

    /**
     * Whether the file at [path] can be opened for writing right now; false
     * while another program still writes it (spec/07 readiness check).
     */
    fun canOpenForWriting(path: String): Boolean
}

sealed interface DirectoryListing {
    data class Listed(val entries: List<FileEntry>) : DirectoryListing

    /** The directory cannot be read (for example no permission); [reason] is for the log. */
    data class Unreadable(val reason: String) : DirectoryListing
}
