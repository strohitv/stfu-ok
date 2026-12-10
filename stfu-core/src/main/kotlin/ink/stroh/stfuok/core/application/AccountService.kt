package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.SignInStart

/** Sign-in, re-authorization and sign-out of channels and of the global mail login (spec/05, spec/06, DEC Q96-Q100). */
class AccountService(
    private val authorization: AuthorizationPort,
    private val accounts: AccountRepository,
    private val playlists: PlaylistPort,
    private val events: EventPublisher,
    private val log: System.Logger = System.getLogger(AccountService::class.java.name),
) : AccountPort {

    override fun startSignIn(caller: CallerContext, kind: SignInKind): UseCaseResult<String> =
        when (val start = authorization.start(kind) {}) {
            is SignInStart.Started -> UseCaseResult.Success(start.authorizationUrl)
            else -> TODO()
        }

    override fun finishSignIn(caller: CallerContext, redirectUrl: String): UseCaseResult<Unit> = TODO()

    override fun cancelSignIn(caller: CallerContext): UseCaseResult<Unit> = TODO()

    override fun signOut(caller: CallerContext, accountId: AccountId): UseCaseResult<Unit> = TODO()

    override fun signOutMail(caller: CallerContext): UseCaseResult<Unit> = TODO()

    override fun accounts(caller: CallerContext): UseCaseResult<AccountOverview> = TODO()
}
