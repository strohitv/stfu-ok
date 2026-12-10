package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.SignInGrant
import ink.stroh.stfuok.core.port.outbound.SignInKind
import ink.stroh.stfuok.core.port.outbound.SignInListener
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel

/**
 * Fake [AuthorizationPort]: the test plays the user and Google. A consent authorizes [channel] or, for the mail
 * sign-in, [mailAddress]; outcomes reach the listener at once, on the test's thread.
 */
class FakeAuthorizationPort(
    var channel: SignedInChannel = SignedInChannel("UC-fake-channel", "Fake channel", "DE"),
    var mailAddress: String = "fake@example.com",
) : AuthorizationPort {
    private var pending: Pair<SignInKind, SignInListener>? = null
    private val grants = mutableMapOf<SignInGrant, AccountId>()
    private val tokens = mutableSetOf<AccountId>()
    private var nextGrant = 1

    override fun start(kind: SignInKind, listener: SignInListener): SignInStart {
        cancel()
        pending = kind to listener
        return SignInStart.Started("https://accounts.example/fake-sign-in?kind=$kind")
    }

    /** The user consents in the browser. */
    fun consent() {
        val (_, listener) = pending ?: error("no pending sign-in")
        pending = null
        val grant = SignInGrant("fake-grant-${nextGrant++}")
        grants[grant] = AccountId(channel.id)
        listener.finished(SignInOutcome.ChannelAuthorized(grant, channel))
    }

    override fun finish(redirectUrl: String) {
        if (redirectUrl == CONSENTED && pending != null) consent()
    }

    override fun cancel() {
        val (_, listener) = pending ?: return
        pending = null
        listener.finished(SignInOutcome.Cancelled)
    }

    override fun keep(grant: SignInGrant) {
        tokens += grants.remove(grant) ?: error("unknown grant $grant")
    }

    override fun discard(grant: SignInGrant) {
        grants.remove(grant)
    }

    override fun isAuthorized(account: AccountId): Boolean = account in tokens

    override fun mailLogin(): String? = TODO("not needed yet")

    override fun signOut(account: AccountId) {
        tokens -= account
    }

    override fun signOutMail() = TODO("not needed yet")

    companion object {
        /** The address the browser shows after the user consented; finishing with it is a consent (DEC Q4). */
        const val CONSENTED = "http://127.0.0.1:1/?state=fake&code=fake-code"
    }
}
