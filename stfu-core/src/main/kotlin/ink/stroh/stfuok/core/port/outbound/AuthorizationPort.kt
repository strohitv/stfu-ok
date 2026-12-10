package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId

/** What a sign-in authorizes: one YouTube channel (DEC Q96) or the one global mail login (DEC Q97). */
enum class SignInKind { CHANNEL, MAIL }

/**
 * Outbound port: Google sign-in in the system browser with a local receiver,
 * the tokens, their refresh and their revocation (spec/05, DEC Q4, Q94-Q100).
 * One sign-in at a time; starting another ends the pending one as cancelled
 * (DEC A2). A sign-in's token is stored only when the core keeps its grant.
 */
interface AuthorizationPort {
    /** Starts a sign-in; [listener] hears its end exactly once, possibly on another thread. */
    fun start(kind: SignInKind, listener: SignInListener): SignInStart

    /** Finishes the pending sign-in with the address the browser shows after consent (DEC Q4); ignored without one. */
    fun finish(redirectUrl: String)

    /** Ends the pending sign-in as cancelled; does nothing without one. */
    fun cancel()

    /** Stores the token of [grant]; from now on its channel or mail login is authorized. */
    fun keep(grant: SignInGrant)

    /** Forgets the token of [grant] without storing it. */
    fun discard(grant: SignInGrant)

    /** Whether a token of [account] is stored (DEC A1). */
    fun isAuthorized(account: AccountId): Boolean

    /** The address of the kept mail login, null without one (DEC Q100). */
    fun mailLogin(): String?

    /** Revokes the token of [account] at Google and deletes it, even if revoking fails. */
    fun signOut(account: AccountId)

    /** Revokes the mail token at Google and deletes it and its address, even if revoking fails. */
    fun signOutMail()
}

sealed interface SignInStart {
    /** The user opens [authorizationUrl] in the system browser. */
    data class Started(val authorizationUrl: String) : SignInStart

    /** The app's Google client is not configured (DEC Q95); [reason] is for the log. */
    data class NotConfigured(val reason: String) : SignInStart

    /** The sign-in could not start, for example no local port; [reason] is for the log. */
    data class Failed(val reason: String) : SignInStart
}

/** Opaque reference to the not yet stored token of a finished sign-in. */
data class SignInGrant(val id: String)

/** The channel a sign-in authorized, read from YouTube right after the sign-in (DEC Q96). */
data class SignedInChannel(val id: String, val title: String, val region: String?)

sealed interface SignInOutcome {
    data class ChannelAuthorized(val grant: SignInGrant, val channel: SignedInChannel) : SignInOutcome

    data class MailAuthorized(val grant: SignInGrant, val address: String) : SignInOutcome

    /** The user refused the consent. */
    data object Denied : SignInOutcome

    /** Cancelled by the user or by a newer sign-in (DEC A2). */
    data object Cancelled : SignInOutcome

    /** The Google login has no YouTube channel. */
    data object NoChannel : SignInOutcome

    /** Any other failure, for example the network or a wrong state; [reason] is for the log. */
    data class Failed(val reason: String) : SignInOutcome
}

fun interface SignInListener {
    fun finished(outcome: SignInOutcome)
}
