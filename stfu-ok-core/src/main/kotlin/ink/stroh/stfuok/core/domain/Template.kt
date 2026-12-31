package ink.stroh.stfuok.core.domain

import java.time.Instant
import java.time.LocalDateTime

/**
 * An upload template (analysis/06 1.1), data only; it belongs to exactly one
 * account (spec/06 rule 1). Title, description, tags and thumbnail path are
 * template text with placeholders and code blocks (evaluated in C10).
 * The defaults are those of the old empty template. Notification settings
 * follow in C14 (DEC Q28a).
 */
data class Template(
    val id: TemplateId,
    val accountId: AccountId,
    val name: String = "",
    val title: String = "",
    val description: String = "",
    val tags: String = "",
    val thumbnailPath: String = "",
    val categoryId: Int = 20,
    val defaultLanguage: String = "de",
    val privacy: Privacy = Privacy.PRIVATE,
    val license: License = License.YOUTUBE,
    val embeddable: Boolean = true,
    val publicStatsViewable: Boolean = false,
    val notifySubscribers: Boolean = true,
    val autoLevels: Boolean = false,
    val stabilize: Boolean = false,
    /** Whether its videos are declared as made for kids (DEC B3); required, "no" by default. */
    val madeForKids: Boolean = false,
    val shouldPublishAt: Boolean = false,
    val publishTimes: List<PublishTime> = emptyList(),
    /** Null until first read; then the next full hour (C11). */
    val nextUploadSuggestion: LocalDateTime? = null,
    val addToPlaylist: Boolean = false,
    val playlistId: String? = null,
    /** DEC Q288 (a): the playlist is added by the playlist service once the video is public, not directly. */
    val playlistViaService: Boolean = false,
    val plannedVideos: List<PlannedVideo> = emptyList(),
    val expertMode: Boolean = false,
    val preparationScript: String = "",
    val cleanupScript: String = "",
    /** Extra JARs for scripts, one per line (DEC QL2, parsed in C10). */
    val extraJars: String = "",
    /** Legacy C# Support (DEC X12, CS3 P3): its scripts run as C# through the user's old installation. */
    val legacyCSharp: Boolean = false,
    /** Desktop and mail notifications for its videos (ADD 7, DEC Q49). */
    val notifications: NotificationSettings = NotificationSettings(),
    /** When the template was moved to the recycle bin (DEC Q168, Q179); null while it is in use. */
    val removedAt: Instant? = null,
) {
    /** analysis/06 1.4: the first entry named like the file, with or without extension, case-insensitive. */
    fun plannedVideoFor(fileName: String, fileNameWithExtension: String): PlannedVideo? =
        plannedVideos.firstOrNull { it.name.equals(fileName, ignoreCase = true) || it.name.equals(fileNameWithExtension, ignoreCase = true) }

    /** Whether its videos get publish times: private, "publish at" on, and at least one time (analysis/06 2.1). */
    val publishes: Boolean get() = privacy == Privacy.PRIVATE && shouldPublishAt && publishTimes.isNotEmpty()

    /** The simple placeholder names of title, description, tags and thumbnail path, in order (analysis/06 1.4). */
    fun placeholderNames(): List<String> = evaluatedFields().flatMap { (_, text) -> namesIn(text) }.distinct()

    /** Whether [name] appears only in the description: its planned value gets a multi-line editor (analysis/06 1.4). */
    fun isOnlyInDescription(name: String): Boolean =
        evaluatedFields().filter { (_, text) -> name in namesIn(text) }.map { it.first } == listOf("description")

    private fun evaluatedFields() = listOf("title" to title, "description" to description, "tags" to tags, "thumbnail" to thumbnailPath)

    private fun namesIn(text: String): List<String> = mutableListOf<String>().also { names ->
        TemplateText.evaluate(text, { name -> names += name; "" }, { "" })
    }

    /** The old validity check (analysis/06 1.8): the evaluated fields with an unclosed `<` or `<<<`. */
    fun malformedFields(): List<String> =
        evaluatedFields()
            .filterNot { (_, text) -> TemplateText.isWellFormed(text) }
            .map { (name, _) -> name }

    companion object {
        /** Id of the empty default template, which is never stored. */
        val EMPTY_ID = TemplateId(0)

        /** The empty default template used when no directory matches (DEC QL13, analysis/05 2.2). */
        fun empty(accountId: AccountId) = Template(EMPTY_ID, accountId)
    }
}
