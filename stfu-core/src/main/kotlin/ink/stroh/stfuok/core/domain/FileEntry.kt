package ink.stroh.stfuok.core.domain

import java.time.Instant

/** A file or directory as the file-system port reports it; plain data, no I/O. */
data class FileEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val hidden: Boolean,
    val size: Long,
    val created: Instant,
    val lastModified: Instant,
)
