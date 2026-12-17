package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.TemplateService
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import kotlin.test.Test
import kotlin.test.assertEquals

/** The minimal template query of F4 (DEC Q160, T4); F5 extends the port. */
class TemplateServiceTest {
    private val caller = CallerContext.LOCAL_DESKTOP
    private val accountA = TestAccounts.A.id

    @Test
    fun listGivesIdAndNameOfTheAccountsTemplatesInOrder() {
        val templates = InMemoryTemplateRepository(
            Template(TemplateId(2), accountA, name = "Let's Play"),
            Template(TemplateId(1), accountA, name = "Vlog"),
            Template(TemplateId(3), TestAccounts.B.id, name = "Other"),
        )

        val listed = TemplateService(templates).list(caller, accountA).orFail()

        // DEC Q167: the account's order is the stored order (here the order of storing), not the id order.
        assertEquals(listOf(TemplateSummary(TemplateId(2), "Let's Play"), TemplateSummary(TemplateId(1), "Vlog")), listed)
        assertEquals(emptyList(), TemplateService(InMemoryTemplateRepository()).list(caller, accountA).orFail())
    }
}
