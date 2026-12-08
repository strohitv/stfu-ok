package ink.stroh.stfuok.core.domain

/** Which part of a long list to return (spec/09 rule 7). */
data class PageRequest(val offset: Int, val limit: Int)

/** One part of a list and the number of all matching items. */
data class Page<out T>(val items: List<T>, val total: Int)
