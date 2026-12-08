package ink.stroh.stfuok.core.domain

/** Order in which found files are queued (old app: FoundFilesOrderByFilter). Stored: never rename. */
enum class SearchOrder {
    NAME_ASCENDING,
    NAME_DESCENDING,
    CREATION_TIME_OLDEST_FIRST,
    CREATION_TIME_NEWEST_FIRST,
    LAST_WRITE_TIME_OLDEST_FIRST,
    LAST_WRITE_TIME_NEWEST_FIRST,
    SIZE_SMALLEST_FIRST,
    SIZE_LARGEST_FIRST,
}
