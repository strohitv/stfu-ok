package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.AccountService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PlaylistService
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.SignInStart
import kotlin.test.Test
import kotlin.test.assertEquals

/** Sign-in, re-authorization and sign-out of channels and of the mail login (spec/05, spec/06, DEC Q96-Q100, A1-A5). */
class AccountServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val authorization = FakeAuthorizationPort()
    private val accounts = InMemoryAccountRepository()
    private val playlistSource = FakePlaylistSource()
    private val playlists = InMemoryPlaylistRepository()
    private val events = EventBus(MutableClock())
    private val log = RecordingLogger()
    private val service = AccountService(authorization, accounts, PlaylistService(playlistSource, playlists, log), events, log)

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
}
