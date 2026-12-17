package ink.stroh.stfuok.core.domain

import java.time.Instant

/**
 * A video that must not be uploaded (again): an uploaded queue entry or a
 * file added by hand (analysis/05 3.4, SC7). Manual entries have no
 * template (DEC Q24c). Entries never change, so they have no version (Q24e).
 */
data class ArchiveEntry(
    val accountId: AccountId,
    val videoFile: String,
    val templateId: TemplateId?,
    val archivedAt: Instant,
    val id: ArchiveEntryId = ArchiveEntryId(0),
    /** The uploaded video's title (DEC Q199); null for hand-added files and blank titles. */
    val title: String? = null,
)
