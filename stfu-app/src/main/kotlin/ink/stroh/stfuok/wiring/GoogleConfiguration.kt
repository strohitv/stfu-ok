package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.credentials.ChoosingCredentialStore
import ink.stroh.stfuok.adapter.youtube.GoogleAuthorization
import ink.stroh.stfuok.adapter.youtube.GoogleCategoryLanguageSource
import ink.stroh.stfuok.adapter.youtube.GoogleClientSource
import ink.stroh.stfuok.adapter.youtube.GooglePlaylistSource
import ink.stroh.stfuok.adapter.youtube.GoogleTimeouts
import ink.stroh.stfuok.adapter.youtube.GoogleUploadPort
import ink.stroh.stfuok.core.application.AccountService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.util.unit.DataSize
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.ExecutorService

/**
 * Google sign-in (spec/05, DEC Q94-Q101). The desktop client comes from STFU_GOOGLE_CLIENT_ID and
 * STFU_GOOGLE_CLIENT_SECRET (environment, or any other Spring property source) or from the client JSON named by
 * stfu.google.client-file; never from the repository. Timeouts: stfu.google.connect-timeout, stfu.google.read-timeout.
 * The YouTube upload (E4a) sends chunks of stfu.youtube.chunk-size; the playlists come from YouTube (E6a).
 */
@Configuration(proxyBeanMethods = false)
class GoogleConfiguration {

    @Bean
    fun googleClientSource(environment: Environment, @Value("\${stfu.google.client-file:}") clientFile: String): GoogleClientSource {
        val variables = listOf(GoogleClientSource.CLIENT_ID, GoogleClientSource.CLIENT_SECRET)
            .mapNotNull { name -> environment.getProperty(name)?.takeIf { it.isNotBlank() }?.let { name to it } }
            .toMap()
        return GoogleClientSource(variables, clientFile.takeIf { it.isNotBlank() }?.let(Path::of))
    }

    @Bean
    fun authorizationPort(
        clients: GoogleClientSource,
        credentials: ChoosingCredentialStore,
        @Value("\${stfu.google.connect-timeout:20s}") connectTimeout: Duration,
        @Value("\${stfu.google.read-timeout:60s}") readTimeout: Duration,
    ): GoogleAuthorization = GoogleAuthorization.onTheNetwork(clients::lookup, credentials, GoogleTimeouts(connectTimeout, readTimeout))

    /** E4a: the video upload in chunks of stfu.youtube.chunk-size; results go to the core's executor (DEC Q31h). */
    @Bean
    fun youTubeUploadPort(
        authorization: GoogleAuthorization,
        @Qualifier("coreExecutor") coreExecutor: ExecutorService,
        @Value("\${stfu.youtube.chunk-size:10MB}") chunkSize: DataSize,
    ): GoogleUploadPort = GoogleUploadPort(authorization, coreExecutor, Math.toIntExact(chunkSize.toBytes()))

    /** E6a: the channel's playlists from YouTube (DEC Q50). */
    @Bean
    fun youTubePlaylistSource(authorization: GoogleAuthorization): GooglePlaylistSource = GooglePlaylistSource(authorization)

    /** E6c: the video categories and languages from YouTube (DEC Q106). */
    @Bean
    fun youTubeCategoryLanguageSource(authorization: GoogleAuthorization): GoogleCategoryLanguageSource =
        GoogleCategoryLanguageSource(authorization)

    @Bean
    fun accountPort(
        authorization: AuthorizationPort,
        accounts: AccountRepository,
        playlists: PlaylistPort,
        categoriesAndLanguages: CategoryLanguagePort,
        events: EventBus,
    ): AccountPort =
        PermissionEnforcement.protect(AccountPort::class.java, AccountService(authorization, accounts, playlists, categoriesAndLanguages, events))
}
