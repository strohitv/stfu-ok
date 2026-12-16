package ink.stroh.stfuok.adapter.ui.account

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** An account port that records every call and answers with [overview]; [inCore] tells where it runs. */
class FakeAccountPort(private val inCore: () -> Boolean = { true }) : AccountPort {
    var overview = AccountOverview(emptyList(), null)
    val calls = mutableListOf<String>()
    var address = "https://accounts.example/auth"
    var refusal: UseCaseError? = null

    private fun call(name: String) {
        check(inCore()) { "$name outside the core executor" }
        calls += name
    }

    override fun startSignIn(caller: CallerContext, kind: SignInKind): UseCaseResult<String> {
        call("startSignIn $kind")
        refusal?.let { refusal = null; return UseCaseResult.Failure(it) }
        return UseCaseResult.Success(address)
    }

    override fun finishSignIn(caller: CallerContext, redirectUrl: String): UseCaseResult<Unit> {
        call("finishSignIn $redirectUrl")
        return UseCaseResult.Success(Unit)
    }

    override fun cancelSignIn(caller: CallerContext): UseCaseResult<Unit> {
        call("cancelSignIn")
        return UseCaseResult.Success(Unit)
    }

    override fun signOut(caller: CallerContext, accountId: AccountId): UseCaseResult<Unit> {
        call("signOut ${accountId.value}")
        return UseCaseResult.Success(Unit)
    }

    override fun signOutMail(caller: CallerContext): UseCaseResult<Unit> {
        call("signOutMail")
        return UseCaseResult.Success(Unit)
    }

    override fun accounts(caller: CallerContext): UseCaseResult<AccountOverview> {
        call("accounts")
        return UseCaseResult.Success(overview)
    }
}
