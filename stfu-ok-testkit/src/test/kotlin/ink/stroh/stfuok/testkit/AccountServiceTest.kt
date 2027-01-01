package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.AccountService
import ink.stroh.stfuok.core.application.CategoryLanguageService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.PlaylistService
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Sign-in, re-authorization and sign-out of channels and of the mail login (spec/05, spec/06, DEC Q96-Q100, A1-A5). */
class AccountServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val authorization = FakeAuthorizationPort()
    private val accounts = InMemoryAccountRepository()
    private val playlistSource = FakePlaylistSource()
    private val playlists = InMemoryPlaylistRepository()
    private val events = EventBus(MutableClock())
    private val log = RecordingLogger()
    private val categorySource = FakeCategoryLanguageSource()
    private val categoriesAndLanguages = InMemoryCategoryLanguageRepository()
    private val service = AccountService(
        authorization,
        accounts,
        PlaylistService(playlistSource, playlists, log),
        CategoryLanguageService(categorySource, categoriesAndLanguages, accounts, "de", log),
        events,
        log,
    )

    @Test
    fun startingASignInGivesTheAddressToOpenInTheBrowser() {
        assertEquals(
            UseCaseResult.Success("https://accounts.example/fake-sign-in?kind=CHANNEL"),
            service.startSignIn(caller, SignInKind.CHANNEL),
        )
    }

    @Test
    fun aSignInThatCannotStartFailsWithItsOwnCodeAndLogsWhy() {
        authorization.refusedStart = SignInStart.NotConfigured("no client")
        val notConfigured = service.startSignIn(caller, SignInKind.CHANNEL)
        authorization.refusedStart = SignInStart.Failed("no free port")
        val failed = service.startSignIn(caller, SignInKind.MAIL)

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.GOOGLE_CLIENT_NOT_CONFIGURED)), notConfigured)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.SIGN_IN_NOT_STARTED)), failed)
        assertEquals(listOf("WARNING Sign-in not started: no client", "WARNING Sign-in not started: no free port"), log.entries)
    }

    private fun events(): List<String> = events.snapshot(caller).orFail().sortedBy { it.timestamp }
        .map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" }

    @Test
    fun aChannelSignInSavesTheAccountKeepsTheTokenAndLoadsThePlaylists() {
        authorization.channel = SignedInChannel("UC-new", "New channel", "AT")
        playlistSource.playlists[AccountId("UC-new")] = listOf(Playlist("PL-1", "Let's Play", Instant.EPOCH))
        service.startSignIn(caller, SignInKind.CHANNEL)

        authorization.consent()

        assertEquals(Account(AccountId("UC-new"), channelId = "UC-new", title = "New channel", region = "AT"), accounts.find(AccountId("UC-new")))
        assertTrue(authorization.isAuthorized(AccountId("UC-new")))
        assertEquals(listOf("PL-1"), playlists.findByAccount(AccountId("UC-new")).map { it.id })
        assertEquals(listOf("ACCOUNT_SIGNED_IN account:UC-new UC-new {}"), events())
    }

    private fun signIn(channel: SignedInChannel) {
        authorization.channel = channel
        service.startSignIn(caller, SignInKind.CHANNEL)
        authorization.consent()
    }

    @Test
    fun aSecondChannelIsRefusedWhileAnotherIsSignedIn() {
        signIn(SignedInChannel("UC-old", "Old channel", null))

        signIn(SignedInChannel("UC-new", "New channel", null))

        assertNull(accounts.find(AccountId("UC-new")))
        assertFalse(authorization.isAuthorized(AccountId("UC-new")))
        assertEquals("SIGN_IN_FAILED signIn null {code=ONLY_ONE_ACCOUNT}", events().last())
    }

    @Test
    fun signingInToAKnownChannelAgainReauthorizesItAndUpdatesItsTitle() {
        signIn(SignedInChannel("UC-old", "Old channel", null))

        signIn(SignedInChannel("UC-old", "Renamed channel", "DE"))

        assertEquals(Account(AccountId("UC-old"), channelId = "UC-old", title = "Renamed channel", region = "DE"), accounts.find(AccountId("UC-old")))
        assertTrue(authorization.isAuthorized(AccountId("UC-old")))
        assertEquals("ACCOUNT_SIGNED_IN account:UC-old UC-old {}", events().last())
    }

    /** DEC Q255: at every start the categories and languages of each signed-in channel are loaded again; others are left alone. */
    @Test
    fun theStartLoadsTheCategoriesAndLanguagesOfTheSignedInChannels() {
        signIn(SignedInChannel("UC-new", "New channel", "AT"))
        accounts.save(Account(AccountId("UC-gone"), channelId = "UC-gone", title = "Signed out", region = "DE"))
        categorySource.calls.clear()
        categorySource.categories[AccountId("UC-new")] = listOf(VideoCategory("20", "Gaming"))

        service.refreshAtStart(caller)

        assertEquals(listOf("categories UC-new AT de", "languages UC-new de"), categorySource.calls)
        assertEquals(listOf(VideoCategory("20", "Gaming")), categoriesAndLanguages.categories(AccountId("UC-new"), "de"))
    }

    /** DEC Q106: after a sign-in the categories of the channel's region and the languages are loaded too. */
    @Test
    fun aChannelSignInLoadsTheCategoriesOfItsRegionAndTheLanguages() {
        categorySource.categories[AccountId("UC-new")] = listOf(VideoCategory("20", "Gaming"))
        categorySource.languages[AccountId("UC-new")] = listOf(VideoLanguage("de", "de", "Deutsch"))

        signIn(SignedInChannel("UC-new", "New channel", "AT"))

        assertEquals(listOf("categories UC-new AT de", "languages UC-new de"), categorySource.calls)
        assertEquals(listOf(VideoCategory("20", "Gaming")), categoriesAndLanguages.categories(AccountId("UC-new"), "de"))
        assertEquals(listOf(VideoLanguage("de", "de", "Deutsch")), categoriesAndLanguages.languages(AccountId("UC-new"), "de"))
    }

    @Test
    fun aFailedPlaylistLoadIsLoggedAndTheSignInStays() {
        playlistSource.failing = PlaylistListing.Failed("timeout")

        signIn(SignedInChannel("UC-new", "New channel", null))

        assertTrue(authorization.isAuthorized(AccountId("UC-new")))
        assertEquals(listOf("WARNING Playlist refresh of UC-new failed: timeout"), log.entries)
        assertEquals("ACCOUNT_SIGNED_IN account:UC-new UC-new {}", events().last())
    }

    @Test
    fun aSignInWithoutAuthorizationEndsWithAStableCode() {
        val ends = listOf<() -> Unit>(
            { authorization.end(SignInOutcome.Denied) },
            { authorization.end(SignInOutcome.NoChannel) },
            { authorization.end(SignInOutcome.Failed("token exchange: 400")) },
            { service.cancelSignIn(caller).orFail() },
        )

        val codes = ends.map { end ->
            service.startSignIn(caller, SignInKind.CHANNEL)
            end()
            events().last()
        }

        assertEquals(
            listOf("SIGN_IN_DENIED", "NO_CHANNEL", "SIGN_IN_FAILED", "SIGN_IN_CANCELLED").map { "SIGN_IN_FAILED signIn null {code=$it}" },
            codes,
        )
        assertEquals(listOf("WARNING Sign-in failed: token exchange: 400"), log.entries)
    }

    @Test
    fun aMailSignInKeepsTheGlobalMailLogin() {
        authorization.mailAddress = "sender@example.com"
        service.startSignIn(caller, SignInKind.MAIL)

        authorization.consent()

        assertEquals("sender@example.com", authorization.mailLogin())
        assertEquals(listOf("MAIL_SIGNED_IN mail null {}"), events())
    }

    @Test
    fun aPastedRedirectAddressFinishesTheSignIn() {
        service.startSignIn(caller, SignInKind.CHANNEL)

        assertEquals(UseCaseResult.Success(Unit), service.finishSignIn(caller, FakeAuthorizationPort.CONSENTED))

        assertTrue(authorization.isAuthorized(AccountId(authorization.channel.id)))
    }

    @Test
    fun aSignedOutChannelKeepsItsDataAndAnotherChannelMaySignIn() {
        signIn(SignedInChannel("UC-old", "Old channel", null))

        assertEquals(UseCaseResult.Success(Unit), service.signOut(caller, AccountId("UC-old")))

        assertFalse(authorization.isAuthorized(AccountId("UC-old")))
        assertEquals("Old channel", accounts.find(AccountId("UC-old"))?.title)
        assertEquals("ACCOUNT_SIGNED_OUT account:UC-old UC-old {}", events().last())
        signIn(SignedInChannel("UC-new", "New channel", null))
        assertTrue(authorization.isAuthorized(AccountId("UC-new")))
    }

    @Test
    fun theMailLoginCanBeSignedOut() {
        service.startSignIn(caller, SignInKind.MAIL)
        authorization.consent()

        assertEquals(UseCaseResult.Success(Unit), service.signOutMail(caller))

        assertNull(authorization.mailLogin())
        assertEquals("MAIL_SIGNED_OUT mail null {}", events().last())
    }

    @Test
    fun theOverviewListsEachAccountWithItsStateAndTheMailLogin() {
        signIn(SignedInChannel("UC-old", "Old channel", null))
        service.signOut(caller, AccountId("UC-old"))
        signIn(SignedInChannel("UC-new", "New channel", null))
        service.startSignIn(caller, SignInKind.MAIL)
        authorization.consent()

        val overview = service.accounts(caller).orFail()

        assertEquals(listOf("UC-new" to true, "UC-old" to false), overview.accounts.map { it.account.id.value to it.authorized })
        assertEquals("fake@example.com", overview.mailLogin)
    }

    @Test
    fun aReaderMayListTheAccountsButNotSignInOrOut() {
        val port = PermissionEnforcement.protect(AccountPort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))
        val denied = UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION")))

        assertEquals(emptyList(), port.accounts(reader).orFail().accounts)
        assertEquals(denied, port.startSignIn(reader, SignInKind.CHANNEL))
        assertEquals(denied, port.finishSignIn(reader, FakeAuthorizationPort.CONSENTED))
        assertEquals(denied, port.cancelSignIn(reader))
        assertEquals(denied, port.signOut(reader, AccountId("UC-old")))
        assertEquals(denied, port.signOutMail(reader))
    }
}
