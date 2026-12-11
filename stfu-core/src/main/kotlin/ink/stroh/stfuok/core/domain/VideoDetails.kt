package ink.stroh.stfuok.core.domain

import java.time.Instant

/**
 * What a job uploads besides the file (DEC Q33c). Empty at first: C10 fills
 * it from the template, E4 adds the remaining fields, C15 the playlist model.
 * Null means "not set".
 */
data class VideoDetails(
    val title: String = "",
    val description: String = "",
    val tags: List<String> = emptyList(),
    val category: String? = null,
    val language: String? = null,
    val license: License? = null,
    val privacy: Privacy? = null,
    val publishAt: Instant? = null,
    val embeddable: Boolean? = null,
    val publicStats: Boolean? = null,
    val thumbnail: String? = null,
    val playlistId: String? = null,
    /** Insert options only (analysis/03 1.3): they cannot change after the upload. */
    val notifySubscribers: Boolean = true,
    val autoLevels: Boolean = false,
    val stabilize: Boolean = false,
    /** Declared as made for kids (DEC B3); always sent. */
    val madeForKids: Boolean = false,
) {
    /** The pipeline steps that must run again when the details change from this to [changed] (analysis/04 1.7). */
    fun stepsAffectedBy(changed: VideoDetails): Set<UploadStep> = buildSet {
        if (thumbnail != changed.thumbnail) add(UploadStep.THUMBNAIL)
        if (detailsPart() != changed.detailsPart()) add(UploadStep.DETAILS)
        if (playlistId != changed.playlistId) add(UploadStep.PLAYLIST)
    }

    /** The fields of the details step whose value differs in [changed] (SC17). */
    fun changedFields(changed: VideoDetails): Set<DetailField> = buildSet {
        if (title != changed.title) add(DetailField.TITLE)
        if (description != changed.description) add(DetailField.DESCRIPTION)
        if (tags != changed.tags) add(DetailField.TAGS)
        if (category != changed.category) add(DetailField.CATEGORY)
        if (language != changed.language) add(DetailField.LANGUAGE)
        if (license != changed.license) add(DetailField.LICENSE)
        if (privacy != changed.privacy) add(DetailField.PRIVACY)
        if (publishAt != changed.publishAt) add(DetailField.PUBLISH_AT)
        if (embeddable != changed.embeddable) add(DetailField.EMBEDDABLE)
        if (publicStats != changed.publicStats) add(DetailField.PUBLIC_STATS)
        if (madeForKids != changed.madeForKids) add(DetailField.MADE_FOR_KIDS)
    }

    /** What the details step sends: everything but the thumbnail, the playlist and the insert options. */
    private fun detailsPart() = copy(thumbnail = null, playlistId = null, notifySubscribers = true, autoLevels = false, stabilize = false)
}
