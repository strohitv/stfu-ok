package ink.stroh.stfuok.playlistservice.app

import ink.stroh.stfuok.playlistservice.adapter.persistence.ServicePersistenceConfiguration
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import ink.stroh.stfuok.playlistservice.adapter.youtube.ServiceGoogleClient
import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.SignInJson
import ink.stroh.stfuok.playlistservice.app.api.ServiceVersion
import ink.stroh.stfuok.playlistservice.app.server.ServerCustomizer
import ink.stroh.stfuok.playlistservice.app.settings.RuntimeSettings
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import ink.stroh.stfuok.playlistservice.app.settings.SettingsFileWriter
import ink.stroh.stfuok.playlistservice.app.tls.TlsMaterial
import ink.stroh.stfuok.playlistservice.app.tls.TlsMaterials
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.info.BuildProperties
import org.springframework.boot.logging.LoggingSystem
import ink.stroh.stfuok.playlistservice.app.start.ContextStop
import ink.stroh.stfuok.playlistservice.app.start.ServiceStop
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.ConfigurableEnvironment
import java.net.InetAddress
import java.net.UnknownHostException
import java.nio.file.Path
import java.time.Clock

/** PS5: settings, access key, certificate and server of the service app. */
@Configuration(proxyBeanMethods = false)
class ServiceWebConfiguration {
    private val log = System.getLogger(ServiceWebConfiguration::class.java.name)

    /** PS7c item 18: POST /api/v1/stop ends the service like Ctrl+C. */
    @Bean
    fun serviceStop(context: ConfigurableApplicationContext): ServiceStop = ContextStop(context)

    @Bean
    fun serviceSettings(environment: ConfigurableEnvironment): ServiceSettings = ServiceSettings.from(environment::getProperty)

    /** P7: the log names the file, never the key. */
    @Bean
    fun accessKey(@Qualifier(ServicePersistenceConfiguration.FOLDER_BEAN) folder: Path): AccessKey =
        AccessKey.open(folder).also { log.log(System.Logger.Level.INFO, "The access key for clients is in {0}", it.file) }

    /** P6: the fingerprint is logged at every start, so users can compare it on first use. */
    @Bean
    fun tlsMaterial(settings: ServiceSettings, @Qualifier(ServicePersistenceConfiguration.FOLDER_BEAN) folder: Path, clock: Clock): TlsMaterial =
        TlsMaterials.load(settings.tls, folder, clock, hostName()).also {
            log.log(System.Logger.Level.INFO, "HTTPS certificate {0}, SHA-256 fingerprint {1}", it.certificate.subjectX500Principal.name, it.fingerprint)
        }

    @Bean
    fun serverCustomizer(settings: ServiceSettings, tls: TlsMaterial) = ServerCustomizer(settings, tls)

    /** PS7a P3: the window signs in with the client this service redeems codes with; the id is not secret. */
    @Bean
    fun signIn(client: ServiceGoogleClient) = SignInJson(client.id, Api.YOUTUBE_SCOPE)

    /** DEC Q295: the build's version, the same as stfu-ok's. */
    @Bean
    fun serviceVersion(build: ObjectProvider<BuildProperties>) = ServiceVersion(build.ifAvailable?.version ?: "unknown")

    @Bean
    fun runtimeSettings(environment: ConfigurableEnvironment, @Qualifier(ServicePersistenceConfiguration.FOLDER_BEAN) folder: Path, logging: LoggingSystem) =
        RuntimeSettings(environment, SettingsFileWriter(folder)) { level ->
            logging.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, org.springframework.boot.logging.LogLevel.valueOf(level.name))
        }

    private fun hostName(): String = try {
        InetAddress.getLocalHost().hostName
    } catch (_: UnknownHostException) {
        "localhost"
    }
}
