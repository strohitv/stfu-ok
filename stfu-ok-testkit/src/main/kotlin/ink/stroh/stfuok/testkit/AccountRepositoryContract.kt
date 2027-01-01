package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Contract every [AccountRepository] implementation must fulfil (the fake and the real adapters). */
abstract class AccountRepositoryContract {

    protected abstract fun createRepository(): AccountRepository

    private val full = Account(AccountId("account-a"), channelId = "UC123", title = "Mein Kanal", region = "DE", mailPermission = true)

    @Test
    fun aSavedAccountIsFoundWithAllItsValuesAndAnUnknownIdFindsNothing() {
        val repository = createRepository()

        repository.save(full)

        assertEquals(full, repository.find(full.id))
        assertNull(repository.find(AccountId("unknown")))
    }


    @Test
    fun savingAgainReplacesTheAccountAndAllAreListedById() {
        val repository = createRepository()
        val b = Account(AccountId("account-b"), title = "B")

        repository.save(b)
        repository.save(full)
        repository.save(full.copy(title = "Neuer Titel", mailPermission = false))

        assertEquals(listOf(full.copy(title = "Neuer Titel", mailPermission = false), b), repository.list())
    }
}
