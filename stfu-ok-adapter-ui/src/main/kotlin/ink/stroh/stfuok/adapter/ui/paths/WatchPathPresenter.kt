package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** One watched directory as the tab shows it (DEC Q161): ready-made texts only. */
data class WatchPathRow(
    val id: WatchPathId,
    val directory: String,
    val details: String,
    val flags: String,
    val mode: String,
    val lastDetected: String,
)

/**
 * Makes the texts of a watched directory (DEC Q161, Q162, T5). A template that is not listed behaves like the empty
 * default template, as the template selection does; times are shown in [zone].
 */
class WatchPathPresenter(private val messages: UiMessages, private val zone: ZoneId) {
    fun row(path: WatchPathView, templateNames: Map<TemplateId, String>, mode: DirectoryMode?): WatchPathRow = WatchPathRow(
        path.id,
        path.directory,
        messages.text("paths.item.details", path.filterPatterns, templateName(path.templateId, templateNames), orderText(path.searchOrder)),
        messages.text("paths.item.flags", yesNo(path.recursive), yesNo(path.includeHidden), yesNo(path.inactive), yesNo(path.moveAfterUpload)),
        messages.text(mode?.let { "paths.mode.${it.name}" } ?: "paths.mode.none"),
        lastDetected(path),
    )

    /** How a template in the recycle bin is named (DEC Q176). */
    fun binnedName(name: String): String = messages.text("paths.template.binned", name)

    fun orderText(order: SearchOrder): String = messages.text("paths.order.${order.name}")

    fun templateName(id: TemplateId, names: Map<TemplateId, String>): String = names[id] ?: messages.text("paths.template.empty")

    private fun yesNo(on: Boolean) = messages.text(if (on) "paths.yes" else "paths.no")

    private fun lastDetected(path: WatchPathView): String {
        val file = path.lastDetectedFile ?: return messages.text("paths.lastDetected.none")
        val at = path.lastDetectedAt?.atZone(zone) ?: return messages.text("paths.lastDetected.none")
        return messages.text("paths.lastDetected", file.substringAfterLast('/').substringAfterLast('\\'), DATE.format(at), TIME.format(at))
    }

    private companion object {
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
