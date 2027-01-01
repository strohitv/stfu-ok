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
    ;

    /** This order over files (DEC Q29b), ties in name order. */
    val comparator: Comparator<FileEntry>
        get() = when (this) {
            NAME_ASCENDING -> BY_NAME
            NAME_DESCENDING -> BY_NAME.reversed()
            CREATION_TIME_OLDEST_FIRST -> compareBy<FileEntry> { it.created }.then(BY_NAME)
            CREATION_TIME_NEWEST_FIRST -> compareByDescending<FileEntry> { it.created }.then(BY_NAME)
            LAST_WRITE_TIME_OLDEST_FIRST -> compareBy<FileEntry> { it.lastModified }.then(BY_NAME)
            LAST_WRITE_TIME_NEWEST_FIRST -> compareByDescending<FileEntry> { it.lastModified }.then(BY_NAME)
            SIZE_SMALLEST_FIRST -> compareBy<FileEntry> { it.size }.then(BY_NAME)
            SIZE_LARGEST_FIRST -> compareByDescending<FileEntry> { it.size }.then(BY_NAME)
        }

    private companion object {
        /** Name order ignoring case, ties in plain character order (DEC Q29d). */
        val BY_NAME: Comparator<FileEntry> = compareBy<FileEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.name }.thenBy { it.name }
    }
}
