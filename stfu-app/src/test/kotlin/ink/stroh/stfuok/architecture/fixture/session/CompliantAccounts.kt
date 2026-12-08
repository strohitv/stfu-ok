package ink.stroh.stfuok.architecture.fixture.session

/** Fixture: a constant is not a holder of the current account. */
const val ACCOUNT_KEY = "account"

/** Fixture: an account type with an immutable constant in its companion. */
class FixtureAccount(val id: String) {
    companion object {
        val NONE = FixtureAccount("")
    }
}

/** Fixture: a stateless singleton about accounts. */
object AccountRules {
    fun valid(account: FixtureAccount) = account.id.isNotEmpty()
}

/** Fixture: an instance field, passed around explicitly, is not static. */
class AccountSelection {
    var selected: FixtureAccount? = null
}
