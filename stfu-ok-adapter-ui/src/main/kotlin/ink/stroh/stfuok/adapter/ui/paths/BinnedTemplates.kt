package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathView

/**
 * The templates in the recycle bin that [paths] still refer to (DEC Q176): the list leaves them out (Q178), so each
 * is read by its id. On the core executor.
 */
internal fun binnedTemplatesOf(
    paths: List<WatchPathView>,
    listed: List<TemplateSummary>,
    templates: TemplatePort,
    caller: CallerContext,
): List<Template> {
    val known = listed.map { it.id }.toSet() + Template.EMPTY_ID
    return paths.map { it.templateId }.distinct().filter { it !in known }
        .mapNotNull { id: TemplateId -> (templates.template(caller, id) as? UseCaseResult.Success)?.value?.takeIf { it.removedAt != null } }
}
