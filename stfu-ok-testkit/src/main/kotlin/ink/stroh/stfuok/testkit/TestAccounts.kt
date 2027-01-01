package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId

/** Two fake accounts, so that every test can show that data and failures stay with their account (spec/06). */
object TestAccounts {
    val A = Account(AccountId("account-a"))
    val B = Account(AccountId("account-b"))
}
