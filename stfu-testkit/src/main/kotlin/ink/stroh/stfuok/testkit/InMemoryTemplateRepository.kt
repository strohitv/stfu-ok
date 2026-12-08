package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

/** In-memory fake of [TemplateRepository], filled with the given templates. */
class InMemoryTemplateRepository(vararg templates: Template) : TemplateRepository {
    private val templates = templates.toList()

    override fun find(id: TemplateId): Template? = templates.find { it.id == id }
}
