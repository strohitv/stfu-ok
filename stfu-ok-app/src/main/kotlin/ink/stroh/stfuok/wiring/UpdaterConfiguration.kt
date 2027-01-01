package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.persistence.DatabaseSettings
import ink.stroh.stfuok.adapter.updater.Ed25519UpdateVerifier
import ink.stroh.stfuok.adapter.updater.GitHubReleaseSource
import ink.stroh.stfuok.adapter.updater.HelperUpdateInstaller
import ink.stroh.stfuok.adapter.updater.HttpUpdateDownloader
import ink.stroh.stfuok.adapter.updater.InstalledNotesPages
import ink.stroh.stfuok.adapter.updater.ResourceReleaseNotes
import ink.stroh.stfuok.adapter.updater.UpdatePlatform
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import java.io.IOException
import java.net.ProxySelector
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Path
import java.security.PublicKey
import java.time.Duration
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * The Updater's adapters (ADD 10, DEC Q122-Q131, J1-J8): GitHub Releases without sign-in, downloads into "updates"
 * beside the database, Ed25519 with the built-in public key, the per-OS helper. Downloads and verifications run on
 * one background thread and report on the core executor.
 */
@Configuration(proxyBeanMethods = false)
class UpdaterConfiguration {
    private val log = System.getLogger(UpdaterConfiguration::class.java.name)

    @Bean
    fun updaterHttpClient(@Value("\${stfuok.google.connect-timeout:20s}") connectTimeout: Duration): HttpClient =
        HttpClient.newBuilder().connectTimeout(connectTimeout).proxy(ProxySelector.getDefault()).followRedirects(HttpClient.Redirect.NORMAL).build()

    @Bean(destroyMethod = "shutdownNow")
    fun updaterWorker(): ExecutorService = Executors.newSingleThreadExecutor(Thread.ofPlatform().name("stfu-ok-updater").daemon(true).factory())

    @Bean
    fun updatePlatform(): UpdatePlatform = UpdatePlatform.current()

    /** DEC Q124: committed by the owner as a resource; until then every release is only a link. */
    @Bean
    fun releasePublicKey(): PublicKeyHolder {
        val pem = UpdaterConfiguration::class.java.getResourceAsStream(PUBLIC_KEY)?.use { String(it.readAllBytes()) }
        if (pem == null) log.log(System.Logger.Level.INFO, "No public key for updates is built in; releases are only offered as links")
        return PublicKeyHolder(pem?.let(Ed25519UpdateVerifier::publicKey))
    }

    @Bean
    fun gitHubReleaseSource(
        http: HttpClient,
        platform: UpdatePlatform,
        key: PublicKeyHolder,
        @Value("\${stfuok.updater.repository:strohitv/stfu-ok}") repository: String,
        @Value("\${stfuok.google.read-timeout:60s}") readTimeout: Duration,
    ): GitHubReleaseSource = GitHubReleaseSource(http, URI.create("https://api.github.com"), repository, platform, key.key != null, readTimeout)

    /** DEC J8: leftovers older than 7 days go at start. */
    @Bean
    fun httpUpdateDownloader(
        http: HttpClient,
        database: DatabaseSettings,
        @Qualifier("updaterWorker") worker: ExecutorService,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): HttpUpdateDownloader =
        HttpUpdateDownloader(http, database.sqliteFile.toAbsolutePath().parent.resolve("updates"), worker::execute, core::execute).also { it.removeLeftovers() }

    @Bean
    fun ed25519UpdateVerifier(
        http: HttpClient,
        key: PublicKeyHolder,
        @Qualifier("updaterWorker") worker: ExecutorService,
        @Qualifier("coreExecutor") core: ExecutorService,
        @Value("\${stfuok.google.read-timeout:60s}") readTimeout: Duration,
    ): Ed25519UpdateVerifier = Ed25519UpdateVerifier(key.key, { location -> fetch(http, location, readTimeout) }, worker::execute, core::execute)

    @Bean
    fun helperUpdateInstaller(platform: UpdatePlatform, database: DatabaseSettings, environment: Environment): HelperUpdateInstaller {
        val logs = environment.getProperty("logging.file.path")?.let { Path.of(it) }
            ?: environment.getProperty("logging.file.name")?.let { Path.of(it).toAbsolutePath().parent }
            ?: database.sqliteFile.toAbsolutePath().parent.resolve("logs")
        return HelperUpdateInstaller(platform, System.getProperty("jpackage.app-path"), database.sqliteFile.toAbsolutePath().parent.resolve("updates"), logs)
    }

    /** In the app's current language (DEC X3, Q243, X5), with their page on GitHub (DEC Q397). */
    @Bean
    fun resourceReleaseNotes(
        messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages,
        @Value("\${stfuok.updater.repository:strohitv/stfu-ok}") repository: String,
        @Value("\${stfuok.version}") version: String,
    ): ResourceReleaseNotes = ResourceReleaseNotes({ messages.locale.language }, pages = InstalledNotesPages(repository, version))

    /** The built-in public key, or null. */
    class PublicKeyHolder(val key: PublicKey?)

    private companion object {
        const val PUBLIC_KEY = "/ink/stroh/stfuok/adapter/updater/release-public-key.pem"

        fun fetch(http: HttpClient, location: String, timeout: Duration): ByteArray {
            val request = HttpRequest.newBuilder(URI.create(location)).header("User-Agent", GitHubReleaseSource.USER_AGENT).timeout(timeout).GET().build()
            val response = http.send(request, HttpResponse.BodyHandlers.ofByteArray())
            if (response.statusCode() != 200) throw IOException("${response.statusCode()} $location")
            return response.body()
        }
    }
}
