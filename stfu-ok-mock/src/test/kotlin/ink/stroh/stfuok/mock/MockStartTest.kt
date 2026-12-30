package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.application.AccountService
import ink.stroh.stfuok.core.application.CategoryLanguageService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PlaylistService
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.testkit.FakeCategoryLanguageSource
import ink.stroh.stfuok.testkit.FakePlaylistSource
import ink.stroh.stfuok.testkit.InMemoryAccountRepository
import ink.stroh.stfuok.testkit.InMemoryCategoryLanguageRepository
import ink.stroh.stfuok.testkit.InMemoryPlaylistRepository
import ink.stroh.stfuok.testkit.MutableClock
import ink.stroh.stfuok.testkit.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals

/** CS7a1 test 5 (P6): the mock is signed in from the start, with the test channel and the test mail. */
class MockStartTest {
    private val later = ArrayDeque<Runnable>()
    private val authorization = InstantAuthorization { later.addLast(it) }
    private val accounts = InMemoryAccountRepository()
    private val log = RecordingLogger()
    private val service = AccountService(
        authorization,
        accounts,
        PlaylistService(FakePlaylistSource(), InMemoryPlaylistRepository(), log),
        CategoryLanguageService(FakeCategoryLanguageSource(), InMemoryCategoryLanguageRepository(), accounts, "de", log),
        EventBus(MutableClock()),
        log,
    )
    private val start = MockStart(service, CallerContext.LOCAL_DESKTOP) { later.addLast(it) }

    /** Runs what was handed on for later, in order, also what that hands on. */
    private fun runLater() {
        while (later.isNotEmpty()) later.removeFirst().run()
    }

    @Test
    fun withNoAccountTheTestChannelAndTheMailAreSignedIn() {
        start.signIn()
        runLater()

        assertEquals(listOf("stfu-ok Testkanal (Mock)"), accounts.list().map { it.title })
        assertEquals(true, authorization.isAuthorized(AccountId("UC-stfu-ok-mock")))
        assertEquals("test@example.invalid", authorization.mailLogin())
    }

    @Test
    fun withTheAccountInTheDatabaseThatOneIsSignedInAgainAndNoSecondOne() {
        accounts.save(Account(AccountId("UC-stfu-ok-mock"), channelId = "UC-stfu-ok-mock", title = "stfu-ok Testkanal (Mock)", region = "DE"))

        start.signIn()
        runLater()

        assertEquals(listOf(AccountId("UC-stfu-ok-mock")), accounts.list().map { it.id })
        assertEquals(true, authorization.isAuthorized(AccountId("UC-stfu-ok-mock")))
    }
}
