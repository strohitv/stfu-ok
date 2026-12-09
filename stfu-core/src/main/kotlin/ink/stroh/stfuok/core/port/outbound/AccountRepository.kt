package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId

/** Outbound port: the accounts the app knows (DEC Q70); filled by the sign-in later. */
interface AccountRepository {
    /** Stores [account], replacing a stored one with the same id. */
    fun save(account: Account)

    fun find(id: AccountId): Account?

    /** All accounts, ordered by id. */
    fun list(): List<Account>
}
