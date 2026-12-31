package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

class InMemoryTemplateRepositoryTest : TemplateRepositoryContract() {
    override fun createRepository(vararg templates: Template): TemplateRepository = InMemoryTemplateRepository(*templates)
}
