package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.SignInListener
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.testkit.FakeAuthorizationPort

/**
 * CS7a1 P5 (DEC Q391): the mock's sign-in. A channel or mail sign-in completes by itself, without a browser, with the
 * test channel or the test mail address, a moment after it started ([later]), as if the user had consented. The tokens
 * live in memory only.
 */
class InstantAuthorization private constructor(
    private val fake: FakeAuthorizationPort,
    private val later: (Runnable) -> Unit,
) : AuthorizationPort by fake {
    constructor(later: (Runnable) -> Unit) : this(FakeAuthorizationPort(CHANNEL, MAIL), later)

    @Synchronized
    override fun start(kind: SignInKind, listener: SignInListener): SignInStart =
        fake.start(kind, listener).also { later(Runnable { consent() }) }

    @Synchronized
    private fun consent() = fake.consent()

    companion object {
        val CHANNEL = SignedInChannel("UC-stfu-ok-mock", "stfu-ok Testkanal (Mock)", "DE")
        const val MAIL = "test@example.invalid"
    }
}
