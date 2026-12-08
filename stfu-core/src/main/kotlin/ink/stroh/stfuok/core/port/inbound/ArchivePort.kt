package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.Instant

/** An archive entry as other adapters see it. */
data class ArchiveEntryView(
    val id: ArchiveEntryId,
    val accountId: AccountId,
    val videoFile: String,
    val templateId: TemplateId?,
    val archivedAt: Instant,
)
