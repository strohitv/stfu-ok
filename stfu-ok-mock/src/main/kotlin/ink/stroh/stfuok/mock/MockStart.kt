package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext

/**
 * CS7a1 P6 (DEC Q391): the mock is signed in from the start, as a user would with "Anmelden": the test channel, then
 * the test mail. One sign-in runs at a time and a second one would cancel the first (DEC A2), so the mail sign-in is
 * handed on to [later] after the channel's: [later] runs its steps in order. A channel account of an earlier start is
 * signed in again, so there is never a second one.
 */
class MockStart(private val accounts: AccountPort, private val caller: CallerContext, private val later: (Runnable) -> Unit) {
    fun signIn() {
        accounts.startSignIn(caller, SignInKind.CHANNEL)
        later(Runnable { accounts.startSignIn(caller, SignInKind.MAIL) })
    }
}
