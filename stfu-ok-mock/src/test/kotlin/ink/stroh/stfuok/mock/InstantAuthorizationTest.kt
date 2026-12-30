package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.outbound.SignInListener
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** CS7a1 test 4 (P5): a sign-in completes by itself, without a browser, with the test channel or the test mail. */
class InstantAuthorizationTest {
    private val later = mutableListOf<Runnable>()
    private val authorization = InstantAuthorization { later += it }
    private val outcomes = mutableListOf<SignInOutcome>()
    private val listener = SignInListener { outcomes += it }

    private fun runLater() {
        val now = later.toList()
        later.clear()
        now.forEach(Runnable::run)
    }

    @Test
    fun aChannelSignInCompletesByItselfWithTheTestChannel() {
        val start = authorization.start(SignInKind.CHANNEL, listener)
        val before = outcomes.toList()
        runLater()
        val authorized = assertIs<SignInOutcome.ChannelAuthorized>(outcomes.single())
        authorization.keep(authorized.grant)

        assertIs<SignInStart.Started>(start)
        assertEquals(emptyList(), before, "the outcome comes after the start, as from the browser")
        assertEquals(SignedInChannel("UC-stfu-ok-mock", "stfu-ok Testkanal (Mock)", "DE"), authorized.channel)
        assertEquals(true, authorization.isAuthorized(AccountId("UC-stfu-ok-mock")))
    }

    @Test
    fun theMailSignInCompletesWithTheTestAddress() {
        authorization.start(SignInKind.MAIL, listener)
        runLater()
        authorization.keep(assertIs<SignInOutcome.MailAuthorized>(outcomes.single()).grant)

        assertEquals("test@example.invalid", authorization.mailLogin())
    }

    @Test
    fun afterSigningOutASignInWorksAgain() {
        authorization.start(SignInKind.CHANNEL, listener)
        runLater()
        authorization.keep(assertIs<SignInOutcome.ChannelAuthorized>(outcomes.last()).grant)
        authorization.signOut(AccountId("UC-stfu-ok-mock"))
        val signedOut = authorization.isAuthorized(AccountId("UC-stfu-ok-mock"))
        authorization.start(SignInKind.CHANNEL, listener)
        runLater()
        authorization.keep(assertIs<SignInOutcome.ChannelAuthorized>(outcomes.last()).grant)

        assertEquals(false, signedOut)
        assertEquals(true, authorization.isAuthorized(AccountId("UC-stfu-ok-mock")))
    }
}
