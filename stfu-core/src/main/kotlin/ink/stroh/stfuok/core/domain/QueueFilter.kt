package ink.stroh.stfuok.core.domain

/** Filter for queue queries; null or empty means no restriction. */
data class QueueFilter(val accountId: AccountId? = null, val states: Set<JobState> = emptySet())
