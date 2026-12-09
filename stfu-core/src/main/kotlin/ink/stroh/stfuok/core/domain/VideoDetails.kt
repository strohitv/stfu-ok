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
)
