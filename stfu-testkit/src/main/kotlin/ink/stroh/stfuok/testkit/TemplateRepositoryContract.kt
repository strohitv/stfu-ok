package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Contract every [TemplateRepository] implementation must fulfil (the fake and the real adapters). */
abstract class TemplateRepositoryContract {

    /** A repository that holds exactly [templates]. */
    protected abstract fun createRepository(vararg templates: Template): TemplateRepository

    @Test
    fun aTemplateIsFoundByItsIdAndAnUnknownIdFindsNothing() {
        val a = Template(TemplateId(1), TestAccounts.A.id)
        val b = Template(TemplateId(2), TestAccounts.B.id)
        val repository = createRepository(a, b)

        assertEquals(b, repository.find(TemplateId(2)))
        assertNull(repository.find(TemplateId(3)))
    }
}
