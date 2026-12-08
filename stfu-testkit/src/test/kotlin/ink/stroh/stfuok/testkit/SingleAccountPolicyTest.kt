package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.SingleAccountPolicy
import ink.stroh.stfuok.testkit.TestAccounts.A
import kotlin.test.Test
import kotlin.test.assertTrue

class SingleAccountPolicyTest {

    private val policy = SingleAccountPolicy()

    @Test
    fun allowsTheFirstAccount() {
        assertTrue(policy.mayConnect(emptyList(), A))
    }
}
