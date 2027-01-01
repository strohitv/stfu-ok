package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.adapter.youtube.GmailNotificationPort
import ink.stroh.stfuok.adapter.youtube.GoogleCategoryLanguageSource
import ink.stroh.stfuok.adapter.youtube.GooglePlaylistSource
import ink.stroh.stfuok.adapter.youtube.GoogleUploadPort
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** spec/05, DEC Q95, Q99: the app signs in to Google with the configured desktop client; no call reaches Google here. */
class GoogleSignInIT {

    @TempDir
    lateinit var directory: Path

    private val caller = CallerContext.LOCAL_DESKTOP

    private fun app(vararg arguments: String): ConfigurableApplicationContext =
        SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}", *arguments)

    @Test
    fun withoutAClientTheSignInIsNotConfigured() {
        app("--STFUOK_GOOGLE_CLIENT_ID=", "--STFUOK_GOOGLE_CLIENT_SECRET=").use { context ->
            assertEquals(
                UseCaseResult.Failure(UseCaseError(ErrorCode.GOOGLE_CLIENT_NOT_CONFIGURED)),
                context.getBean(AccountPort::class.java).startSignIn(caller, SignInKind.CHANNEL),
            )
        }
    }

    @Test
    fun withATestClientTheSignInStartsOnTheLoopbackAddressAndCanBeCancelled() {
        app("--STFUOK_GOOGLE_CLIENT_ID=test-id.apps.googleusercontent.com", "--STFUOK_GOOGLE_CLIENT_SECRET=test-secret").use { context ->
            val accounts = context.getBean(AccountPort::class.java)

            val address = assertIs<UseCaseResult.Success<String>>(accounts.startSignIn(caller, SignInKind.CHANNEL)).value

            assertTrue(address.startsWith("https://accounts.google.com/o/oauth2/auth?"), address)
            assertTrue("client_id=test-id.apps.googleusercontent.com" in address, address)
            assertTrue(Regex("redirect_uri=http://127\\.0\\.0\\.1:\\d+&").containsMatchIn(address), address)
            assertEquals(UseCaseResult.Success(Unit), accounts.cancelSignIn(caller))
        }
    }


    /** E4a: the context uploads with the YouTube adapter, in chunks of stfuok.youtube.chunk-size (default 10 MiB). */
    @Test
    fun theContextHasTheYouTubeUploadPortWithTheConfiguredChunkSize() {
        val sizes = listOf(emptyArray(), arrayOf("--stfuok.youtube.chunk-size=1MB")).map { arguments ->
            app(*arguments).use { context -> context.getBean("youTubeUploadPort", GoogleUploadPort::class.java).chunkSize }
        }

        assertEquals(listOf(10 * 1024 * 1024, 1024 * 1024), sizes)
    }

    /** E6a, DEC Q50: the context lists playlists with the YouTube adapter (the test configuration puts its fake first). */
    @Test
    fun theContextHasTheYouTubePlaylistSource() {
        app().use { context -> assertIs<GooglePlaylistSource>(context.getBean("youTubePlaylistSource")) }
    }

    /** E6c, DEC Q106: the context lists categories and languages with the YouTube adapter (the test configuration puts its fake first). */
    @Test
    fun theContextHasTheYouTubeCategoryLanguageSource() {
        app().use { context -> assertIs<GoogleCategoryLanguageSource>(context.getBean("youTubeCategoryLanguageSource")) }
    }

    /** E7, DEC Q110, Q111: the context sends mails with the Gmail adapter (the test configuration puts its fake first). */
    @Test
    fun theContextHasTheGmailMailAdapter() {
        app().use { context -> assertIs<GmailNotificationPort>(context.getBean("gmailNotificationPort")) }
    }
}
