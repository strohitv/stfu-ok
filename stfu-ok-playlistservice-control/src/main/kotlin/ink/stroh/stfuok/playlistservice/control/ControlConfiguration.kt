package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.ossecrets.OsPasswordEntries
import ink.stroh.stfuok.playlistservice.client.HttpPlaylistServiceClient
import ink.stroh.stfuok.playlistservice.setup.ServiceSetup
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.Ticker
import ink.stroh.stfuok.playlistservice.window.WindowTexts
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Path
import java.time.Clock
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService

/** The control program's parts (PS7c); the desktop start is [ControlUiStart]. */
@Configuration(proxyBeanMethods = false)
class ControlConfiguration {
    private val osName: String = System.getProperty("os.name")
    private val home: String = System.getProperty("user.home")

    @Bean
    fun controlFolder(@Value("\${stfuok.control.folder:}") folder: String): Path =
        ControlFolder.ensure(folder.takeIf { it.isNotBlank() }?.let(Path::of) ?: ControlFolder.of(emptyArray(), osName, home, System.getenv()))

    @Bean
    fun controlSettingsFile(@Qualifier("controlFolder") folder: Path) = ControlSettingsFile(folder)

    /** DEC Q314 (c): opened when first needed, so a missing store only matters for another service. */
    @Bean
    fun otherServiceKey() = OtherServiceKey { OsPasswordEntries.open(osName, OtherServiceKey.SERVICE) }

    @Bean
    fun clientFactory(): ClientFactory = ClientFactory { HttpPlaylistServiceClient(it) }

    @Bean
    fun controlTexts(settings: ControlSettingsFile) = ControlTexts(ControlTexts.languageAtStart(settings.load().language, Locale.getDefault()))

    @Bean
    fun errorTexts(texts: ControlTexts) = ErrorTexts(WindowTexts(texts.locale))

    @Bean(destroyMethod = "shutdownNow")
    fun controlWorker(): ExecutorService = Executors.newVirtualThreadPerTaskExecutor()

    @Bean(destroyMethod = "shutdownNow")
    fun controlScheduler(): ScheduledExecutorService =
        Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("stfu-ok-control-timer").daemon(true).factory())

    @Bean
    fun controlTicker(scheduler: ScheduledExecutorService): Ticker = ExecutorTicker(scheduler)

    /** DEC Q314 (c): read again each time, so saved settings count at once. */
    @Bean
    fun serviceTargets(settings: ControlSettingsFile, key: OtherServiceKey): () -> ServiceTarget =
        { ServiceTarget.of(settings.load(), LocalService.folder(null, osName, home, System.getenv()), key) }

    @Bean
    fun controlModel(
        texts: ControlTexts,
        @Qualifier("controlWorker") worker: ExecutorService,
        ticker: Ticker,
        targets: () -> ServiceTarget,
        clients: ClientFactory,
        settings: ControlSettingsFile,
        setups: ServiceSetups,
        /** PS11 (DEC Q375 b): the control program's start argument, handed on to a service started with java -jar. */
        @Value("\${stfuok.playlistservice.google.client-file:}") clientFile: String,
    ) = ControlModel(
        texts, worker, FxExecutor, ticker, targets,
        starter = ServiceStarter(
            jar = { ServiceJar.find(settings.load().serviceJar, ServiceJar.own()) },
            clientFile = clientFile.takeIf { it.isNotBlank() }?.let(Path::of),
        ),
        clients = clients,
        setup = setups.forThisComputer(),
        command = { LocalService.setupCommand(settings.load(), osName) },
        startWithWindow = { settings.load().startWithWindow },
    ) { ServiceTarget.state(it, clients) }

    @Bean
    fun serviceSetups(): ServiceSetups = ServiceSetups(ServiceSetup::forThisComputer)

    @Bean
    fun autostart(): Autostart = Autostart.of(osName, Path.of(home), System.getenv())

    @Bean
    fun clock(): Clock = Clock.systemDefaultZone()
}
