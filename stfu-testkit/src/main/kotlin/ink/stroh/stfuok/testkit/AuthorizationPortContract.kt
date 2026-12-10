package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.SignInKind
import ink.stroh.stfuok.core.port.outbound.SignInListener
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import org.junit.jupiter.api.Test
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Contract every [AuthorizationPort] must fulfil: the fake and the Google adapter (spec/05, DEC Q94-Q100).
 * Google, as the implementation sees it, answers with [channel] for a channel sign-in and [mailAddress] for the
 * mail sign-in.
 */
abstract class AuthorizationPortContract {

    protected val channel = SignedInChannel("UC-contract-channel", "Contract channel", "DE")
    protected val mailAddress = "contract@example.com"

    protected abstract fun createPort(): AuthorizationPort

    /** The user consents in the browser opened at [authorizationUrl], and the browser follows the redirect. */
    protected abstract fun consentInBrowser(authorizationUrl: String)

    /** The user consents, but the browser cannot reach the app: returns the address it shows (DEC Q4). */
    protected abstract fun consentWithoutRedirect(authorizationUrl: String): String

    /** A listener that keeps the outcomes it hears; outcomes may come from another thread. */
    protected class Outcomes : SignInListener {
        private val heard = LinkedBlockingQueue<SignInOutcome>()

        override fun finished(outcome: SignInOutcome) {
            heard.add(outcome)
        }

        fun next(): SignInOutcome = heard.poll(10, TimeUnit.SECONDS) ?: fail("no sign-in outcome within 10 s")
    }

    protected fun AuthorizationPort.started(kind: SignInKind, outcomes: Outcomes): String =
        assertIs<SignInStart.Started>(start(kind, outcomes)).authorizationUrl

    @Test
    fun aChannelSignInIsAuthorizedOnlyAfterItsGrantIsKept() {
        val port = createPort()
        val outcomes = Outcomes()

        consentInBrowser(port.started(SignInKind.CHANNEL, outcomes))

        val authorized = assertIs<SignInOutcome.ChannelAuthorized>(outcomes.next())
        assertEquals(channel, authorized.channel)
        assertFalse(port.isAuthorized(AccountId(channel.id)))
        port.keep(authorized.grant)
        assertTrue(port.isAuthorized(AccountId(channel.id)))
    }

    @Test
    fun aDiscardedGrantStoresNothing() {
        val port = createPort()
        val outcomes = Outcomes()
        consentInBrowser(port.started(SignInKind.CHANNEL, outcomes))

        port.discard(assertIs<SignInOutcome.ChannelAuthorized>(outcomes.next()).grant)

        assertFalse(port.isAuthorized(AccountId(channel.id)))
    }

    @Test
    fun cancellingOrStartingAnotherSignInEndsThePendingOneAsCancelled() {
        val port = createPort()
        val first = Outcomes()
        val second = Outcomes()
        port.started(SignInKind.CHANNEL, first)

        port.started(SignInKind.CHANNEL, second)
        port.cancel()

        assertEquals(SignInOutcome.Cancelled, first.next())
        assertEquals(SignInOutcome.Cancelled, second.next())
        port.cancel()
    }

    @Test
    fun aPastedRedirectAddressFinishesTheSignIn() {
        val port = createPort()
        val outcomes = Outcomes()
        val shown = consentWithoutRedirect(port.started(SignInKind.CHANNEL, outcomes))

        port.finish(shown)

        assertEquals(channel, assertIs<SignInOutcome.ChannelAuthorized>(outcomes.next()).channel)
    }

    @Test
    fun aSignedOutChannelIsNoLongerAuthorized() {
        val port = createPort()
        val outcomes = Outcomes()
        consentInBrowser(port.started(SignInKind.CHANNEL, outcomes))
        port.keep(assertIs<SignInOutcome.ChannelAuthorized>(outcomes.next()).grant)

        port.signOut(AccountId(channel.id))

        assertFalse(port.isAuthorized(AccountId(channel.id)))
        port.signOut(AccountId(channel.id))
    }

    @Test
    fun theKeptMailLoginShowsItsAddressUntilItIsSignedOut() {
        val port = createPort()
        val outcomes = Outcomes()
        consentInBrowser(port.started(SignInKind.MAIL, outcomes))

        val authorized = assertIs<SignInOutcome.MailAuthorized>(outcomes.next())
        assertEquals(mailAddress, authorized.address)
        assertNull(port.mailLogin())
        port.keep(authorized.grant)
        assertEquals(mailAddress, port.mailLogin())

        port.signOutMail()

        assertNull(port.mailLogin())
        port.signOutMail()
    }
}
