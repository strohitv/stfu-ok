package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.AccountRepository

class InMemoryAccountRepository : AccountRepository {
    private val accounts = mutableMapOf<AccountId, Account>()

    override fun save(account: Account) {
        accounts[account.id] = account
    }

    override fun find(id: AccountId): Account? = accounts[id]

    override fun list(): List<Account> = accounts.values.sortedBy { it.id.value }
}
