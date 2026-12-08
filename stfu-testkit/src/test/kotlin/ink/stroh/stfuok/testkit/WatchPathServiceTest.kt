package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.domain.AccountId
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchPathServiceTest {

    private val accountA = AccountId("account-a")
    private val service = WatchPathService(InMemoryWatchPathRepository())

    @Test
    fun listIsEmptyForAnAccountWithoutDirectories() {
        assertEquals(emptyList(), service.list(accountA))
    }
}
