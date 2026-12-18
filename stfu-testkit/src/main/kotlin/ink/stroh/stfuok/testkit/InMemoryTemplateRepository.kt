package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import java.time.LocalDateTime

/** In-memory fake of [TemplateRepository], filled with the given templates. */
class InMemoryTemplateRepository(vararg templates: Template) : TemplateRepository {
    private val templates = templates.toMutableList()

    override fun add(template: Template): Template {
        val stored = template.copy(id = TemplateId((templates.maxOfOrNull { it.id.value } ?: 0) + 1))
        templates += stored
        return stored
    }

    override fun update(template: Template): Template? {
        val index = templates.indexOfFirst { it.id == template.id }.takeIf { it >= 0 } ?: return null
        templates[index] = template.copy(accountId = templates[index].accountId, removedAt = templates[index].removedAt)
        return templates[index]
    }

    override fun saveRemovedAt(id: TemplateId, at: java.time.Instant?) {
        templates.replaceAll { if (it.id == id) it.copy(removedAt = at) else it }
    }

    override fun find(id: TemplateId): Template? = templates.find { it.id == id }

    override fun delete(id: TemplateId) {
        templates.removeAll { it.id == id }
    }

    override fun findByAccount(accountId: AccountId): List<Template> = templates.filter { it.accountId == accountId }

    override fun swapOrder(first: TemplateId, second: TemplateId) {
        val a = templates.indexOfFirst { it.id == first }
        val b = templates.indexOfFirst { it.id == second }
        if (a >= 0 && b >= 0) templates[a] = templates[b].also { templates[b] = templates[a] }
    }

    override fun saveNextUploadSuggestion(id: TemplateId, suggestion: LocalDateTime) {
        templates.replaceAll { if (it.id == id) it.copy(nextUploadSuggestion = suggestion) else it }
    }
}
