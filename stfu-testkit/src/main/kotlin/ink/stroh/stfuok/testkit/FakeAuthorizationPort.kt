package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.SignInGrant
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
    private val channelGrants = mutableMapOf<SignInGrant, AccountId>()
    private val mailGrants = mutableMapOf<SignInGrant, String>()
    private val tokens = mutableSetOf<AccountId>()
    private var mail: String? = null
    private var nextGrant = 1

    /** When set, every sign-in fails to start with this. */
    var refusedStart: SignInStart? = null

    override fun start(kind: SignInKind, listener: SignInListener): SignInStart {
        refusedStart?.let { return it }
        cancel()
        pending = kind to listener
        return SignInStart.Started("https://accounts.example/fake-sign-in?kind=$kind")
    }

    /** The user consents in the browser. */
    fun consent() {
        val (kind, listener) = pending ?: error("no pending sign-in")
        pending = null
        val grant = SignInGrant("fake-grant-${nextGrant++}")
        when (kind) {
            SignInKind.CHANNEL -> {
                channelGrants[grant] = AccountId(channel.id)
                listener.finished(SignInOutcome.ChannelAuthorized(grant, channel))
            }
            SignInKind.MAIL -> {
                mailGrants[grant] = mailAddress
                listener.finished(SignInOutcome.MailAuthorized(grant, mailAddress))
            }
        }
    }

    /** The pending sign-in ends with [outcome], for example denied by the user. */
    fun end(outcome: SignInOutcome) {
        val (_, listener) = pending ?: error("no pending sign-in")
        pending = null
        listener.finished(outcome)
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
        channelGrants.remove(grant)?.let { tokens += it }
        mailGrants.remove(grant)?.let { mail = it }
    }

    override fun discard(grant: SignInGrant) {
        channelGrants.remove(grant)
        mailGrants.remove(grant)
    }

    override fun isAuthorized(account: AccountId): Boolean = account in tokens

    override fun mailLogin(): String? = mail

    override fun signOut(account: AccountId) {
        tokens -= account
    }

    override fun signOutMail() {
        mail = null
    }

    companion object {
        /** The address the browser shows after the user consented; finishing with it is a consent (DEC Q4). */
        const val CONSENTED = "http://127.0.0.1:1/?state=fake&code=fake-code"
    }
}
