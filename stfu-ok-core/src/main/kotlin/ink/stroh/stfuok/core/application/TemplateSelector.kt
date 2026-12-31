package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateSelection
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

/**
 * Picks the template for a video file (ADD 4, DEC QL13). The entry then
 * belongs to the account that owns the template (spec/06). Used by the
 * AutoUploader scan (C5) and the add-videos dialog; not a port itself.
 */
class TemplateSelector(private val templates: TemplateRepository, rules: PathRules) {
    private val selection = TemplateSelection(rules)

    fun select(file: String, candidates: List<WatchPath>, fallbackAccount: AccountId): Template {
        val directory = closest(file, candidates) ?: return Template.empty(fallbackAccount)
        // DEC Q176: a template in the recycle bin is not used until it is restored.
        return templates.find(directory.templateId)?.takeIf { it.removedAt == null } ?: Template.empty(fallbackAccount)
    }

    /** The directory nearest to [file] among [candidates] (QL13), or null. */
    fun closest(file: String, candidates: List<WatchPath>): WatchPath? = selection.closest(file, candidates)
}
