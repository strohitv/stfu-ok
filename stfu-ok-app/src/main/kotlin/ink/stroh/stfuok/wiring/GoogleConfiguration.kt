package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.credentials.ChoosingCredentialStore
import ink.stroh.stfuok.adapter.youtube.GmailNotificationPort
import ink.stroh.stfuok.adapter.youtube.GmailSender
import ink.stroh.stfuok.adapter.youtube.GoogleAuthorization
import ink.stroh.stfuok.adapter.youtube.GoogleCategoryLanguageSource
import ink.stroh.stfuok.adapter.youtube.GoogleClientSource
import ink.stroh.stfuok.adapter.youtube.GooglePlaylistSource
import ink.stroh.stfuok.adapter.youtube.GoogleTimeouts
import ink.stroh.stfuok.adapter.youtube.GoogleUploadPort
import ink.stroh.stfuok.adapter.youtube.NotificationMailWriter
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.util.unit.DataSize
import java.nio.file.Path
import java.time.Duration
import java.time.ZoneId
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Google sign-in (spec/05, DEC Q94-Q101). The desktop client comes from STFUOK_GOOGLE_CLIENT_ID and
 * STFUOK_GOOGLE_CLIENT_SECRET (environment, or any other Spring property source) or from the client JSON named by
 * stfuok.google.client-file; never from the repository. Timeouts: stfuok.google.connect-timeout, stfuok.google.read-timeout.
 * The YouTube upload (E4a) sends chunks of stfuok.youtube.chunk-size; the playlists come from YouTube (E6a); mails go
 * through Gmail (E7).
 */
@Configuration(proxyBeanMethods = false)
class GoogleConfiguration {

    @Bean
    fun googleClientSource(environment: Environment, @Value("\${stfuok.google.client-file:}") clientFile: String): GoogleClientSource {
        val variables = listOf(GoogleClientSource.CLIENT_ID, GoogleClientSource.CLIENT_SECRET)
            .mapNotNull { name -> environment.getProperty(name)?.takeIf { it.isNotBlank() }?.let { name to it } }
            .toMap()
        return GoogleClientSource(variables, clientFile.takeIf { it.isNotBlank() }?.let(Path::of))
    }

    @Bean
    fun authorizationPort(
        clients: GoogleClientSource,
        credentials: ChoosingCredentialStore,
        @Value("\${stfuok.google.connect-timeout:20s}") connectTimeout: Duration,
        @Value("\${stfuok.google.read-timeout:60s}") readTimeout: Duration,
        messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages,
    ): GoogleAuthorization = GoogleAuthorization.onTheNetwork(clients::lookup, credentials, GoogleTimeouts(connectTimeout, readTimeout)) { messages.locale }

    /** E4a: the video upload in chunks of stfuok.youtube.chunk-size; results go to the core's executor (DEC Q31h). */
    @Bean
    fun youTubeUploadPort(
        authorization: GoogleAuthorization,
        @Qualifier("coreExecutor") coreExecutor: ExecutorService,
        @Value("\${stfuok.youtube.chunk-size:10MB}") chunkSize: DataSize,
    ): GoogleUploadPort = GoogleUploadPort(authorization, coreExecutor, Math.toIntExact(chunkSize.toBytes()))

    /** E6a: the channel's playlists from YouTube (DEC Q50). */
    @Bean
    fun youTubePlaylistSource(authorization: GoogleAuthorization): GooglePlaylistSource = GooglePlaylistSource(authorization)

    /**
     * E7: the mail notifications through Gmail with the global mail login (DEC Q108-Q112), sent on one background
     * thread; at the end it waits at most 30 s for queued mails. The failed mail names the log folder (DEC Q112).
     */
    @Bean(destroyMethod = "close")
    fun gmailNotificationPort(
        authorization: GoogleAuthorization,
        accounts: AccountRepository,
        previews: ThumbnailPreviewPort,
        environment: Environment,
        messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages,
    ): GmailNotificationPort {
        val logFolder = environment.getProperty("logging.file.path")
            ?: environment.getProperty("logging.file.name")?.let { Path.of(it).toAbsolutePath().parent.toString() }
            ?: ""
        val writer = NotificationMailWriter(accounts, previews, logFolder, ZoneId.systemDefault(), { messages.locale })
        val thread = Thread.ofPlatform().name("mail-notifications").daemon(true).factory()
        return GmailNotificationPort(writer, GmailSender(authorization)::send, Executors.newSingleThreadExecutor(thread))
    }

    /** E6c: the video categories and languages from YouTube (DEC Q106). */
    @Bean
    fun youTubeCategoryLanguageSource(authorization: GoogleAuthorization): GoogleCategoryLanguageSource =
        GoogleCategoryLanguageSource(authorization)
}
