package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.BearerToken
import com.google.api.client.auth.oauth2.ClientParametersAuthentication
import com.google.api.client.auth.oauth2.Credential
import com.google.api.client.auth.oauth2.CredentialRefreshListener
import com.google.api.client.auth.oauth2.DataStoreCredentialRefreshListener
import com.google.api.client.auth.oauth2.StoredCredential
import com.google.api.client.auth.oauth2.TokenResponseException
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow
import ink.stroh.stfuok.oauth.Redirect
import com.google.api.client.googleapis.auth.oauth2.GoogleOAuthConstants
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse
import com.google.api.client.http.GenericUrl
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.client.http.HttpResponseException
import com.google.api.client.http.HttpTransport
import com.google.api.client.http.UrlEncodedContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.gmail.Gmail
import com.google.api.services.youtube.YouTube
import com.google.api.services.youtube.YouTubeScopes
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.SignInGrant
import ink.stroh.stfuok.core.port.outbound.SignInListener
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

/**
 * [AuthorizationPort] on Google's OAuth client library (spec/05, DEC Q94-Q101): the desktop flow with PKCE and the
 * [LoopbackReceiver], tokens in the credential store through [CredentialDataStore]. Tokens, codes and the client
 * secret are never logged.
 */
class GoogleAuthorization(
    private val clients: () -> ClientLookup,
    private val credentials: CredentialStore,
    private val transport: HttpTransport,
    private val timeouts: GoogleTimeouts,
    private val random: SecureRandom = SecureRandom(),
    private val runInBackground: (Runnable) -> Unit = { Thread.ofVirtual().name("google-sign-in").start(it) },
    private val log: System.Logger = System.getLogger(GoogleAuthorization::class.java.name),
    /** The language of the page the browser shows after sign-in, read at each sign-in (DEC X3, Q243, X5). */
    private val language: () -> java.util.Locale = { java.util.Locale.GERMAN },
) : AuthorizationPort, AutoCloseable {
    private val channelTokens = CredentialDataStore.forChannels(credentials)
    private val mailTokens = CredentialDataStore.forMail(credentials)
    private val grants = ConcurrentHashMap<SignInGrant, Granted>()
    private val lock = Any()
    private var pending: Attempt? = null

    override fun start(kind: SignInKind, listener: SignInListener): SignInStart {
        val client = when (val lookup = clients()) {
            is ClientLookup.Configured -> lookup.client
            is ClientLookup.NotConfigured -> return SignInStart.NotConfigured(lookup.reason)
        }
        cancel()
        val receiver = LoopbackReceiver(randomText(), language())
        val attempt = Attempt(kind, client, listener, receiver)
        val address = try {
            attempt.authorizationUrl()
        } catch (e: IOException) {
            return SignInStart.Failed("the local receiver cannot start: ${e.message}")
        }
        synchronized(lock) { pending = attempt }
        runInBackground(attempt)
        return SignInStart.Started(address)
    }

    override fun finish(redirectUrl: String) {
        synchronized(lock) { pending }?.receiver?.accept(redirectUrl)
    }

    override fun cancel() {
        synchronized(lock) { pending.also { pending = null } }?.receiver?.stop()
    }

    /** Cancels a pending sign-in, so that its receiver stops and the app can exit. */
    override fun close() = cancel()

    override fun keep(grant: SignInGrant) {
        val granted = grants.remove(grant) ?: return
        when (granted.kind) {
            SignInKind.CHANNEL -> channelTokens.set(granted.owner, granted.token)
            SignInKind.MAIL -> {
                mailTokens.set(CredentialDataStore.MAIL_USER, granted.token)
                credentials.save(MAIL_ADDRESS, granted.owner)
            }
        }
    }

    override fun discard(grant: SignInGrant) {
        grants.remove(grant)
    }

    override fun isAuthorized(account: AccountId): Boolean = channelTokens.get(account.value) != null

    override fun mailLogin(): String? = mailTokens.get(CredentialDataStore.MAIL_USER)?.let { credentials.load(MAIL_ADDRESS) }

    override fun signOut(account: AccountId) {
        val token = channelTokens.get(account.value) ?: return
        revoke(token)
        channelTokens.delete(account.value)
    }

    override fun signOutMail() {
        val token = mailTokens.get(CredentialDataStore.MAIL_USER) ?: return
        revoke(token)
        mailTokens.delete(CredentialDataStore.MAIL_USER)
        credentials.delete(MAIL_ADDRESS)
    }

    /** Runs [call] with the YouTube client of [account]'s stored token (for the upload and playlist adapters). */
    fun <T> withYouTube(account: AccountId, call: (YouTube) -> T): GoogleCall<T> = withYouTube(account, null, call)

    /** Like [withYouTube]; [extra] runs on every request after the token and the timeouts are set, for retries. */
    fun <T> withYouTube(account: AccountId, extra: HttpRequestInitializer?, call: (YouTube) -> T): GoogleCall<T> =
        withToken(channelTokens, account.value) { call(youTubeOf(it, extra)) }

    /** Runs [call] with the credential of the global mail login (DEC Q97, A5), for the mail adapter. */
    fun <T> withMail(call: (Credential) -> T): GoogleCall<T> = withToken(mailTokens, CredentialDataStore.MAIL_USER, call)

    /** Runs [call] with the Gmail client of the global mail login (DEC Q97, Q111), for the mail adapter. */
    fun <T> withGmail(call: (Gmail) -> T): GoogleCall<T> = withMail { credential ->
        call(
            Gmail.Builder(transport, JSON) { request ->
                credential.initialize(request)
                timeouts.initialize(request)
            }.setApplicationName(APPLICATION).build(),
        )
    }

    /**
     * Runs [call] with a credential built from the token that [tokens] keeps for [user]. It refreshes the token when
     * needed and saves the refreshed one; a refused token needs a new sign-in, a network failure is temporary.
     */
    private fun <T> withToken(tokens: CredentialDataStore, user: String, call: (Credential) -> T): GoogleCall<T> {
        val token = tokens.get(user) ?: return GoogleCall.AuthorizationRequired("no token stored")
        val client = when (val lookup = clients()) {
            is ClientLookup.Configured -> lookup.client
            is ClientLookup.NotConfigured -> return GoogleCall.AuthorizationRequired("the Google client is not configured: ${lookup.reason}")
        }
        val credential = credentialOf(client, DataStoreCredentialRefreshListener(user, tokens))
            .setAccessToken(token.accessToken)
            .setRefreshToken(token.refreshToken)
            .setExpirationTimeMilliseconds(token.expirationTimeMilliseconds)
        return try {
            GoogleCall.Done(call(credential))
        } catch (e: TokenResponseException) {
            GoogleCall.AuthorizationRequired("Google refused the token: ${e.details?.error ?: e.statusCode}")
        } catch (e: HttpResponseException) {
            throw e
        } catch (e: IOException) {
            GoogleCall.Temporary("${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /** Revokes [token] at Google; a failure is logged (without the token) and never stops the sign-out. */
    private fun revoke(token: StoredCredential) {
        val content = UrlEncodedContent(mapOf("token" to (token.refreshToken ?: token.accessToken)))
        try {
            transport.createRequestFactory(timeouts).buildPostRequest(GenericUrl(REVOKE_URL), content).execute().disconnect()
        } catch (e: IOException) {
            val reason = if (e is HttpResponseException) "HttpResponseException ${e.statusCode}" else e.javaClass.simpleName
            log.log(System.Logger.Level.WARNING, "Revoking a token at Google failed, it is deleted here anyway: {0}", reason)
        }
    }

    private fun youTubeOf(credential: Credential, extra: HttpRequestInitializer?): YouTube = YouTube.Builder(transport, JSON) { request ->
        credential.initialize(request)
        timeouts.initialize(request)
        extra?.initialize(request)
    }.setApplicationName(APPLICATION).build()

    /** A credential that can refresh itself at Google's token endpoint and tells [refreshListeners] about it. */
    private fun credentialOf(client: GoogleClient, vararg refreshListeners: CredentialRefreshListener): Credential =
        Credential.Builder(BearerToken.authorizationHeaderAccessMethod())
        .setRefreshListeners(refreshListeners.toList())
        .setTransport(transport)
        .setRequestInitializer(timeouts)
        .setJsonFactory(JSON)
        .setTokenServerEncodedUrl(GoogleOAuthConstants.TOKEN_SERVER_URL)
        .setClientAuthentication(ClientParametersAuthentication(client.id, client.secret))
        .build()

    private fun randomText(): String = ByteArray(32).also(random::nextBytes).let(BASE64::encodeToString)

    /** One sign-in: from the authorization address to the outcome (DEC A2: at most one pending). */
    private inner class Attempt(
        val kind: SignInKind,
        val client: GoogleClient,
        val listener: SignInListener,
        val receiver: LoopbackReceiver,
    ) : Runnable {
        private val verifier = randomText()
        private val state = receiver.expectedState
        private val flow = GoogleAuthorizationCodeFlow.Builder(transport, JSON, client.id, client.secret, scopesOf(kind))
            .setAccessType("offline")
            .setRequestInitializer(timeouts)
            .build()

        fun authorizationUrl(): String = flow.newAuthorizationUrl()
            .setRedirectUri(receiver.redirectUri)
            .setState(state)
            .set("prompt", "consent")
            .set("code_challenge", BASE64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray())))
            .set("code_challenge_method", "S256")
            .build()

        override fun run() {
            val outcome = try {
                outcomeOf(receiver.await())
            } catch (e: Exception) {
                // Any failure ends the attempt; the listener must always hear the end.
                SignInOutcome.Failed("${e.javaClass.simpleName}: ${e.message}")
            } finally {
                receiver.stop()
                synchronized(lock) { if (pending === this) pending = null }
            }
            listener.finished(outcome)
        }

        private fun outcomeOf(redirect: Redirect): SignInOutcome = when (redirect) {
            is Redirect.Code -> authorized(exchange(redirect.code))
            Redirect.Denied -> SignInOutcome.Denied
            Redirect.Cancelled -> SignInOutcome.Cancelled
            Redirect.WrongState -> SignInOutcome.Failed("the redirect has a foreign state")
            is Redirect.Error -> SignInOutcome.Failed("Google reported: ${redirect.reason}")
        }

        private fun exchange(code: String): GoogleTokenResponse =
            flow.newTokenRequest(code).setRedirectUri(receiver.redirectUri).set("code_verifier", verifier).execute()

        private fun authorized(token: GoogleTokenResponse): SignInOutcome {
            val credential = credentialOf(client).setFromTokenResponse(token)
            val stored = StoredCredential(credential)
            val grant = SignInGrant(randomText())
            return when (kind) {
                SignInKind.CHANNEL -> {
                    val channel = ownChannel(credential) ?: return SignInOutcome.NoChannel
                    grants[grant] = Granted(kind, channel.id, stored)
                    SignInOutcome.ChannelAuthorized(grant, channel)
                }
                SignInKind.MAIL -> {
                    val address = token.parseIdToken().payload.email ?: return SignInOutcome.Failed("the ID token holds no address")
                    grants[grant] = Granted(kind, address, stored)
                    SignInOutcome.MailAuthorized(grant, address)
                }
            }
        }

        private fun ownChannel(credential: Credential): SignedInChannel? {
            val youTube = youTubeOf(credential, null)
            val found = youTube.channels().list(listOf("snippet")).setMine(true).execute().items?.firstOrNull() ?: return null
            return SignedInChannel(found.id, found.snippet.title, found.snippet.country)
        }
    }

    /** The token of a finished sign-in that the core has not kept yet; [owner] is the channel id or the address. */
    private class Granted(val kind: SignInKind, val owner: String, val token: StoredCredential)

    companion object {
        private val JSON = GsonFactory.getDefaultInstance()
        private val BASE64 = Base64.getUrlEncoder().withoutPadding()
        private const val APPLICATION = "stfu-ok"
        private const val REVOKE_URL = "https://oauth2.googleapis.com/revoke"

        /** The address of the mail login, kept next to its token (DEC Q100). */
        private val MAIL_ADDRESS = CredentialKey(null, "google-mail-address")

        /**
         * The adapter on the network: the JDK's HttpURLConnection, which follows the JVM's proxy selector, so the
         * proxy settings of the operating system apply (spec/05 "Network", DEC Q99).
         */
        fun onTheNetwork(clients: () -> ClientLookup, credentials: CredentialStore, timeouts: GoogleTimeouts, language: () -> java.util.Locale = { java.util.Locale.GERMAN }) =
            GoogleAuthorization(clients, credentials, NetHttpTransport(), timeouts, language = language)

        /** DEC Q98, Q100: one scope for a channel; sending only, plus the address, for the mail login. */
        fun scopesOf(kind: SignInKind): List<String> = when (kind) {
            SignInKind.CHANNEL -> listOf(YouTubeScopes.YOUTUBE)
            SignInKind.MAIL -> listOf("https://www.googleapis.com/auth/gmail.send", "openid", "email")
        }
    }
}
