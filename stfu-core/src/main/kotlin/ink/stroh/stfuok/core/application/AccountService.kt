package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.domain.SingleAccountPolicy
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart

/** Sign-in, re-authorization and sign-out of channels and of the global mail login (spec/05, spec/06, DEC Q96-Q100). */
class AccountService(
    private val authorization: AuthorizationPort,
    private val accounts: AccountRepository,
    private val playlists: PlaylistPort,
    private val categoriesAndLanguages: CategoryLanguagePort,
    private val events: EventPublisher,
    private val log: System.Logger = System.getLogger(AccountService::class.java.name),
    private val policy: SingleAccountPolicy = SingleAccountPolicy(),
) : AccountPort {

    override fun startSignIn(caller: CallerContext, kind: SignInKind): UseCaseResult<String> =
        when (val start = authorization.start(kind) { finished(caller, it) }) {
            is SignInStart.Started -> UseCaseResult.Success(start.authorizationUrl)
            is SignInStart.NotConfigured -> notStarted(ErrorCode.GOOGLE_CLIENT_NOT_CONFIGURED, start.reason)
            is SignInStart.Failed -> notStarted(ErrorCode.SIGN_IN_NOT_STARTED, start.reason)
        }

    private fun notStarted(code: ErrorCode, reason: String): UseCaseResult<String> {
        log.log(System.Logger.Level.WARNING, "Sign-in not started: {0}", reason)
        return UseCaseResult.Failure(UseCaseError(code))
    }

    private fun finished(caller: CallerContext, outcome: SignInOutcome) {
        when (outcome) {
            is SignInOutcome.ChannelAuthorized -> channelAuthorized(caller, outcome)
            is SignInOutcome.MailAuthorized -> {
                authorization.keep(outcome.grant)
                events.publish(EventType.MAIL_SIGNED_IN, MAIL_ENTITY, null)
            }
            SignInOutcome.Denied -> signInFailed(ErrorCode.SIGN_IN_DENIED)
            SignInOutcome.Cancelled -> signInFailed(ErrorCode.SIGN_IN_CANCELLED)
            SignInOutcome.NoChannel -> signInFailed(ErrorCode.NO_CHANNEL)
            is SignInOutcome.Failed -> {
                log.log(System.Logger.Level.WARNING, "Sign-in failed: {0}", outcome.reason)
                signInFailed(ErrorCode.SIGN_IN_FAILED)
            }
        }
    }

    private fun signInFailed(code: ErrorCode) =
        events.publish(EventType.SIGN_IN_FAILED, "signIn", null, mapOf("code" to code.name))

    private fun channelAuthorized(caller: CallerContext, outcome: SignInOutcome.ChannelAuthorized) {
        val channel = outcome.channel
        val account = Account(AccountId(channel.id), channelId = channel.id, title = channel.title, region = channel.region)
        val connected = accounts.list().filter { authorization.isAuthorized(it.id) }
        if (!policy.mayConnect(connected, accounts.find(account.id) ?: account)) {
            authorization.discard(outcome.grant)
            signInFailed(ErrorCode.ONLY_ONE_ACCOUNT)
            return
        }
        authorization.keep(outcome.grant)
        accounts.save(account)
        playlists.refreshPlaylists(caller, account.id)
        categoriesAndLanguages.refreshCategories(caller, account.id)
        categoriesAndLanguages.refreshLanguages(caller, account.id)
        events.publish(EventType.ACCOUNT_SIGNED_IN, "account:${account.id.value}", account.id)
    }

    /**
     * DEC Q255: at every start the categories and languages of each signed-in channel are loaded again; a failure keeps
     * the stored ones and is logged by the refresh. Called by the app at start, so not on the port.
     */
    fun refreshAtStart(caller: CallerContext) {
        accounts.list().filter { authorization.isAuthorized(it.id) }.forEach { account ->
            categoriesAndLanguages.refreshCategories(caller, account.id)
            categoriesAndLanguages.refreshLanguages(caller, account.id)
        }
    }

    override fun finishSignIn(caller: CallerContext, redirectUrl: String): UseCaseResult<Unit> {
        authorization.finish(redirectUrl)
        return UseCaseResult.Success(Unit)
    }

    override fun cancelSignIn(caller: CallerContext): UseCaseResult<Unit> {
        authorization.cancel()
        return UseCaseResult.Success(Unit)
    }

    override fun signOut(caller: CallerContext, accountId: AccountId): UseCaseResult<Unit> {
        authorization.signOut(accountId)
        events.publish(EventType.ACCOUNT_SIGNED_OUT, "account:${accountId.value}", accountId)
        return UseCaseResult.Success(Unit)
    }

    override fun signOutMail(caller: CallerContext): UseCaseResult<Unit> {
        authorization.signOutMail()
        events.publish(EventType.MAIL_SIGNED_OUT, MAIL_ENTITY, null)
        return UseCaseResult.Success(Unit)
    }

    override fun accounts(caller: CallerContext): UseCaseResult<AccountOverview> = UseCaseResult.Success(
        AccountOverview(
            accounts.list().map { AccountState(it, authorization.isAuthorized(it.id)) },
            authorization.mailLogin(),
        ),
    )

    private companion object {
        const val MAIL_ENTITY = "mail"
    }
}
