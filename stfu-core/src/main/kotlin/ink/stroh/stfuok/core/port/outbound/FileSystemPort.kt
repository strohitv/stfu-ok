package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.FileEntry

/** Outbound port: read-only view of the file system for the AutoUploader scan. */
interface FileSystemPort {
    /** The entry at [path], or null if nothing exists there. */
    fun stat(path: String): FileEntry?
}
