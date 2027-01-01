package ink.stroh.stfuok.core.domain

/** Placeholder values for one planned video, matched by file name (analysis/06 1.4). */
data class PlannedVideo(val name: String, val fields: Map<String, String>) {
    /** The value for a placeholder name; field names compare trimmed and lowercased (analysis/06 1.4). */
    fun field(name: String): String = fields.entries.firstOrNull { it.key.trim().lowercase() == name }?.value ?: ""
}
