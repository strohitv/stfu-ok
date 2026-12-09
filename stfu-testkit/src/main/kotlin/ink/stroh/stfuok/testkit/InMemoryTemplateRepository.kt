package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import java.time.LocalDateTime

/** In-memory fake of [TemplateRepository], filled with the given templates. */
class InMemoryTemplateRepository(vararg templates: Template) : TemplateRepository {
    private val templates = templates.toMutableList()

    override fun find(id: TemplateId): Template? = templates.find { it.id == id }

    override fun saveNextUploadSuggestion(id: TemplateId, suggestion: LocalDateTime) {
        templates.replaceAll { if (it.id == id) it.copy(nextUploadSuggestion = suggestion) else it }
    }
}
