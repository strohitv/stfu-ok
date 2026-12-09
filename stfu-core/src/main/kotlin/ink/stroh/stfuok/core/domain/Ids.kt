package ink.stroh.stfuok.core.domain

@JvmInline
value class AccountId(val value: String)

@JvmInline
value class TemplateId(val value: Long)

@JvmInline
value class WatchPathId(val value: Long)

@JvmInline
value class QueueEntryId(val value: Long)

@JvmInline
value class ArchiveEntryId(val value: Long)

/** A video prepared in the add-videos dialog but not queued yet (DEC Q56). */
@JvmInline
value class DraftId(val value: Long)
