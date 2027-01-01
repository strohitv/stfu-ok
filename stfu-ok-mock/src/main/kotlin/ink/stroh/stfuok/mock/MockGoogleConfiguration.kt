package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.application.CredentialStoreService
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.CredentialStoreKind
import ink.stroh.stfuok.core.domain.CredentialStoreStatus
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CredentialStorePort
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.testkit.FakeCategoryLanguageSource
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.keys.FxStart
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationListener
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * CS7a1 P5-P10 (DEC Q391): the fakes in place of Google's adapter and of the OS secure storage: the instant sign-in,
 * the timed upload, three playlists, a few categories and languages, mails to the log, credentials in memory; at the
 * start the test channel and mail are signed in, and every window says "(Mock)".
 */
@Configuration(proxyBeanMethods = false)
class MockGoogleConfiguration {

    /** The sign-ins complete a moment after they started, one after the other (MockStart). */
    @Bean(destroyMethod = "shutdownNow")
    fun mockSignInSteps(): ScheduledExecutorService =
        Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("mock-sign-in").daemon(true).factory())

    @Bean
    fun authorizationPort(mockSignInSteps: ScheduledExecutorService): InstantAuthorization =
        InstantAuthorization { step -> mockSignInSteps.schedule(step, SIGN_IN_MILLIS, TimeUnit.MILLISECONDS) }

    @Bean
    fun youTubeUploadPort(scheduler: SchedulerPort): TimedUploadPort =
        TimedUploadPort(scheduler) { file -> runCatching { Files.size(Path.of(file)) }.getOrDefault(0L) }

    @Bean
    fun youTubePlaylistSource(): MockPlaylistSource = MockPlaylistSource()

    @Bean
    fun youTubeCategoryLanguageSource(): FakeCategoryLanguageSource = FakeCategoryLanguageSource().apply {
        val channel = AccountId(InstantAuthorization.CHANNEL.id)
        categories[channel] = listOf(VideoCategory("20", "Gaming"), VideoCategory("27", "Bildung"), VideoCategory("24", "Unterhaltung"))
        languages[channel] = listOf(VideoLanguage("de", "de", "Deutsch"), VideoLanguage("en", "en", "Englisch"))
    }

    @Bean
    fun mailNotificationPort(): LoggedMail = LoggedMail()

    /** P9: nothing goes to the OS secure storage. */
    @Bean
    fun credentialStore(): CredentialStore = InMemoryCredentialStore()

    /** The store's status for the settings: not the OS store; its reason says why. */
    @Bean
    fun credentialStorePort(): CredentialStorePort = PermissionEnforcement.protect(
        CredentialStorePort::class.java,
        CredentialStoreService { CredentialStoreStatus(CredentialStoreKind.FILE_FALLBACK, "stfu-ok-mock: in memory only") },
    )

    /** P6, P10: signed in from the start; the window titles say "(Mock)" where windows open. */
    @Bean
    fun mockAtStart(
        accounts: AccountPort,
        mockSignInSteps: ScheduledExecutorService,
        @Value("\${stfuok.ui.enabled:true}") windows: Boolean,
    ): ApplicationListener<ApplicationReadyEvent> = ApplicationListener {
        if (windows) FxStart().run { MockTitles.install() }
        MockStart(accounts, CallerContext.LOCAL_DESKTOP) { step -> mockSignInSteps.schedule(step, SIGN_IN_MILLIS, TimeUnit.MILLISECONDS) }.signIn()
    }

    private companion object {
        const val SIGN_IN_MILLIS = 300L
    }
}
