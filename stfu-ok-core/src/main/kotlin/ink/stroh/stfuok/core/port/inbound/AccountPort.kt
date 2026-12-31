package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind

/**
 * Inbound port: sign-in, re-authorization and sign-out of channels (DEC Q96) and of the global mail login
 * (DEC Q97), and the list of accounts (spec/06). A sign-in ends later, in the browser or by a pasted address
 * (DEC Q4); its result arrives as an event: ACCOUNT_SIGNED_IN, MAIL_SIGNED_IN or SIGN_IN_FAILED.
 */
interface AccountPort {
    /** Starts a sign-in of [kind] and returns the address to open in the system browser; ends a pending one. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun startSignIn(caller: CallerContext, kind: SignInKind): UseCaseResult<String>

    /** Finishes the pending sign-in with the address the browser shows after consent (DEC Q4). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun finishSignIn(caller: CallerContext, redirectUrl: String): UseCaseResult<Unit>

    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun cancelSignIn(caller: CallerContext): UseCaseResult<Unit>

    /** Signs [accountId] out; its data stays (DEC A1). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun signOut(caller: CallerContext, accountId: AccountId): UseCaseResult<Unit>

    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun signOutMail(caller: CallerContext): UseCaseResult<Unit>

    @RequiresPermission(Permission.READ)
    fun accounts(caller: CallerContext): UseCaseResult<AccountOverview>
}

/** The known accounts, each with whether a token is stored (DEC A1), and the mail login's address (DEC Q100). */
data class AccountOverview(val accounts: List<AccountState>, val mailLogin: String?)

data class AccountState(val account: Account, val authorized: Boolean)
