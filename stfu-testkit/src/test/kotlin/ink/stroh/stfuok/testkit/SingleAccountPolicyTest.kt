package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.SingleAccountPolicy
import ink.stroh.stfuok.testkit.TestAccounts.A
import ink.stroh.stfuok.testkit.TestAccounts.B
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SingleAccountPolicyTest {

    private val policy = SingleAccountPolicy()

    @Test
    fun allowsTheFirstAccount() {
        assertTrue(policy.mayConnect(emptyList(), A))
    }

    @Test
    fun rejectsASecondAccount() {
        assertFalse(policy.mayConnect(listOf(A), B))
    }

    @Test
    fun allowsReauthorizingTheConnectedAccount() {
        assertTrue(policy.mayConnect(listOf(A), A))
    }
}
