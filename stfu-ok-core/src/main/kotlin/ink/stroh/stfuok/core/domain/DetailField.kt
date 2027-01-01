package ink.stroh.stfuok.core.domain

/** A field of [VideoDetails] that the details step sends to YouTube; only the changed ones go there (SC17). */
enum class DetailField {
    TITLE,
    DESCRIPTION,
    TAGS,
    CATEGORY,
    LANGUAGE,
    LICENSE,
    PRIVACY,
    PUBLISH_AT,
    EMBEDDABLE,
    PUBLIC_STATS,
    MADE_FOR_KIDS,
}
