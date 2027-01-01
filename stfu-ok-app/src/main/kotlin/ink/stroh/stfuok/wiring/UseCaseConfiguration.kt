package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.core.application.TemplateBinService
import ink.stroh.stfuok.core.port.inbound.TemplateBinPort
import ink.stroh.stfuok.adapter.export.JacksonExportWriter
import ink.stroh.stfuok.adapter.playlistservice.ClientPlaylistServiceConnector
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceClientSettings
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort
import ink.stroh.stfuok.adapter.playlistservice.ClientPlaylistTaskPort
import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.EventPublisher
import ink.stroh.stfuok.core.application.ExportService
import ink.stroh.stfuok.core.application.ManualUploadService
import ink.stroh.stfuok.core.application.MoveAfterUpload
import ink.stroh.stfuok.core.application.NotificationService
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.PlaylistService
import ink.stroh.stfuok.core.application.PlaylistServiceConnectionService
import ink.stroh.stfuok.core.application.CategoryLanguageService
import ink.stroh.stfuok.core.application.PostUploadActions
import ink.stroh.stfuok.core.application.QueueService
import ink.stroh.stfuok.core.application.RunControlService
import ink.stroh.stfuok.core.application.ScriptSessions
import ink.stroh.stfuok.core.application.TaskbarProgressService
import ink.stroh.stfuok.core.application.LegacyCSharpSupport
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.application.TemplateSelector
import ink.stroh.stfuok.core.application.UpdateService
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.application.VideoQueuing
import ink.stroh.stfuok.core.application.TemplateService
import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.application.SettingsService
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.BandwidthLimitPort
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.ExportPort
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository
import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes
import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import ink.stroh.stfuok.core.port.outbound.TransactionPort
import ink.stroh.stfuok.core.port.outbound.UpdateDownloader
import ink.stroh.stfuok.core.port.outbound.UpdateInstaller
import ink.stroh.stfuok.core.port.outbound.UpdateVerifier
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import java.time.Clock
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.random.RandomGenerator

/**
 * Creates the use cases of the framework-free core as beans behind their
 * inbound ports. Every inbound port is wrapped by PermissionEnforcement, the
 * one place that checks the caller's permissions.
 */
@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

    /** DEC Q31h: the one thread on which the adapters call the core, one task after the other. */
    @Bean(destroyMethod = "shutdownNow")
    fun coreExecutor(): ExecutorService = Executors.newSingleThreadExecutor { task -> Thread(task, "stfu-ok-core").apply { isDaemon = true } }


    /** DEC Q42a: publish times and suggestions are local times in the system zone; instants stay zone-free. */
    @Bean
    fun clock(): Clock = Clock.systemDefaultZone()

    /** Case sensitivity and separators of the running system (DEC L3). */
    @Bean
    fun systemPathRules(): PathRules = PathRules.forOsName(System.getProperty("os.name"))

    @Bean
    fun eventBus(clock: Clock): EventBus = EventBus(clock)

    /** Primary, because the unprotected event bus is an EventPort too. */
    @Bean
    @Primary
    fun eventPort(eventBus: EventBus): EventPort = PermissionEnforcement.protect(EventPort::class.java, eventBus)

    /** Subscribes to the events when created (spec/08). */
    @Bean
    fun taskbarProgressService(
        queue: QueueRepository,
        fs: FileSystemPort,
        events: EventBus,
        scheduler: SchedulerPort,
        clock: Clock,
        taskbar: TaskbarProgressPort,
    ): TaskbarProgressService = TaskbarProgressService(queue, fs, events, scheduler, clock, taskbar)

    /** DEC Q160: the template list for the paths view; F5 extends the port. */
    @Bean
    fun templatePort(templates: TemplateRepository, settings: TemplateSettingsRepository, events: EventPublisher, clock: Clock): TemplatePort =
        PermissionEnforcement.protect(TemplatePort::class.java, TemplateService(templates, settings, events, clock))

    /** F14 (DEC Q175, Q237, Q238): the template recycle bin. */
    @Bean
    fun templateBinPort(
        templates: TemplateRepository,
        watchPaths: WatchPathRepository,
        queue: QueueRepository,
        archive: ArchiveRepository,
        events: EventPublisher,
        transactions: TransactionPort,
    ): TemplateBinPort = PermissionEnforcement.protect(
        TemplateBinPort::class.java, TemplateBinService(templates, watchPaths, queue, archive, events, transactions),
    )

    @Bean
    fun playlistPort(source: PlaylistSourcePort, repository: PlaylistRepository): PlaylistPort =
        PermissionEnforcement.protect(PlaylistPort::class.java, PlaylistService(source, repository))

    /** DEC Q106: names in the app's UI language (DEC Q137). */
    @Bean
    fun categoryLanguagePort(
        source: CategoryLanguageSourcePort,
        repository: CategoryLanguageRepository,
        accounts: AccountRepository,
        messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages,
    ): CategoryLanguagePort =
        PermissionEnforcement.protect(CategoryLanguagePort::class.java, CategoryLanguageService(source, repository, accounts, { messages.locale.language }))

    /** DEC Q149-Q151: the settings dialog; the AutoUploader reads what it saves at its next start. */
    @Bean
    fun settingsPort(
        autoUploaderSettings: AutoUploaderSettingsRepository,
        templateSettings: TemplateSettingsRepository,
        endActionSettings: EndActionSettingsRepository,
        uiSettings: UiSettingsRepository,
    ): SettingsPort = PermissionEnforcement.protect(SettingsPort::class.java, SettingsService(autoUploaderSettings, templateSettings, endActionSettings, uiSettings))

    /** DEC Q289, PS7b P3: the connection to the playlist service; its access key stays in the credential store. */
    @Bean
    fun playlistServiceConnectionPort(
        settings: PlaylistServiceSettingsRepository,
        credentials: CredentialStore,
        connector: PlaylistServiceConnector,
    ): PlaylistServiceConnectionPort =
        PermissionEnforcement.protect(PlaylistServiceConnectionPort::class.java, PlaylistServiceConnectionService(settings, credentials, connector))

    /** PS7b P3: the connector on the PS6 client (HTTPS, the remembered certificate, DEC Q277). */
    @Bean
    fun playlistServiceConnector(): PlaylistServiceConnector = ClientPlaylistServiceConnector()

    @Bean
    fun watchPathPort(repository: WatchPathRepository, events: EventPublisher, rules: PathRules, templates: TemplateRepository): WatchPathPort =
        PermissionEnforcement.protect(WatchPathPort::class.java, WatchPathService(repository, events, rules, templates))

    /** The global extra-JAR list is stored in a later step (DEC Q39d). */
    @Bean
    fun templateEvaluator(scripts: ScriptPort, rules: PathRules, legacyCSharp: LegacyCSharpSupport): TemplateEvaluator =
        TemplateEvaluator(scripts, rules, legacyCSharp = legacyCSharp)

    @Bean
    fun scriptSessions(evaluator: TemplateEvaluator, templates: TemplateRepository, eventBus: EventBus): ScriptSessions =
        ScriptSessions(evaluator, templates, eventBus)

    @Bean
    fun notificationService(desktop: DesktopNotificationPort, mail: MailNotificationPort): NotificationService =
        NotificationService(desktop, mail)

    @Bean
    fun videoQueuing(
        queue: QueueRepository,
        events: EventPublisher,
        evaluator: TemplateEvaluator,
        sessions: ScriptSessions,
        templates: TemplateRepository,
        rules: PathRules,
        watchPaths: WatchPathRepository,
        notifications: NotificationService,
    ): VideoQueuing = VideoQueuing(queue, events, evaluator, sessions, TemplateSelector(templates, rules), watchPaths, templates, notifications)

    /** The Updater (ADD 10, DEC Q61-Q66) checks against the version of this build. */
    @Bean
    fun updatePort(
        @Value("\${stfuok.version}") installedVersion: String,
        source: ReleaseSource,
        settings: UpdaterSettingsRepository,
        downloader: UpdateDownloader,
        verifier: UpdateVerifier,
        installer: UpdateInstaller,
        eventBus: EventBus,
        runControls: RunControlPort,
        notes: InstalledReleaseNotes,
    ): UpdatePort = PermissionEnforcement.protect(
        UpdatePort::class.java,
        UpdateService(installedVersion, source, settings, downloader, verifier, installer, eventBus, runControls, notes),
    )

    /** The add-videos dialog (DEC Q56); keeps the drafts in memory, so they end with the app. */
    @Bean
    fun manualUploadPort(
        watchPaths: WatchPathRepository,
        templates: TemplateRepository,
        rules: PathRules,
        evaluator: TemplateEvaluator,
        fs: FileSystemPort,
        queue: QueueRepository,
        archive: ArchiveRepository,
        clock: Clock,
        videoQueuing: VideoQueuing,
    ): ManualUploadPort = PermissionEnforcement.protect(
        ManualUploadPort::class.java,
        ManualUploadService(watchPaths, TemplateSelector(templates, rules), evaluator, fs, queue, archive, templates, clock, videoQueuing),
    )

    @Bean
    fun queuePort(
        queue: QueueRepository,
        templates: TemplateRepository,
        events: EventPublisher,
        videoQueuing: VideoQueuing,
        previews: ThumbnailPreviewPort,
    ): QueuePort = PermissionEnforcement.protect(QueuePort::class.java, QueueService(queue, templates, events, videoQueuing, previews))

    @Bean
    fun archiveService(
        queue: QueueRepository,
        archive: ArchiveRepository,
        events: EventPublisher,
        clock: Clock,
        videoQueuing: VideoQueuing,
        transactions: TransactionPort,
    ): ArchiveService =
        ArchiveService(queue, archive, events, clock, transactions, videoQueuing)

    /** Primary, because the unprotected archive service is an ArchivePort too. */
    /** DEC Q79-Q81: the JSON export of all user data, written with Jackson by the export adapter. */
    @Bean
    fun exportPort(
        accounts: AccountRepository,
        templates: TemplateRepository,
        watchPaths: WatchPathRepository,
        queue: QueueRepository,
        archive: ArchiveRepository,
        autoUploaderSettings: AutoUploaderSettingsRepository,
        updaterSettings: UpdaterSettingsRepository,
        playlistServiceSettings: PlaylistServiceSettingsRepository,
        endActionSettings: EndActionSettingsRepository,
        templateSettings: TemplateSettingsRepository,
        uiSettings: UiSettingsRepository,
        clock: Clock,
        @Value("\${stfuok.version}") appVersion: String,
    ): ExportPort = PermissionEnforcement.protect(
        ExportPort::class.java,
        ExportService(
            accounts, templates, watchPaths, queue, archive, autoUploaderSettings, updaterSettings, playlistServiceSettings,
            endActionSettings, templateSettings, JacksonExportWriter(), clock, appVersion, ui = uiSettings,
        ),
    )

    @Bean
    @Primary
    fun archivePort(archiveService: ArchiveService): ArchivePort = PermissionEnforcement.protect(ArchivePort::class.java, archiveService)

    @Bean
    fun autoUploaderService(
        fs: FileSystemPort,
        queue: QueueRepository,
        archive: ArchiveRepository,
        templates: TemplateRepository,
        events: EventPublisher,
        rules: PathRules,
        watchPaths: WatchPathRepository,
        archiveService: ArchiveService,
        scheduler: SchedulerPort,
        clock: Clock,
        changes: DirectoryChangeSource,
        videoQueuing: VideoQueuing,
        settings: AutoUploaderSettingsRepository,
    ): AutoUploaderService = AutoUploaderService(
        fs, queue, archive, templates, events, rules, watchPaths, archiveService, scheduler, clock, changes, videoQueuing,
        settings,
    )

    /** Primary, because the unprotected AutoUploader service is an AutoUploaderPort too; run control uses that one. */
    @Bean
    @Primary
    fun autoUploaderPort(autoUploaderService: AutoUploaderService): AutoUploaderPort =
        PermissionEnforcement.protect(AutoUploaderPort::class.java, autoUploaderService)

    @Bean
    fun runControlPort(
        autoUploaderService: AutoUploaderService,
        uploadRoutine: UploadRoutine,
        watchPaths: WatchPathRepository,
        events: EventBus,
        queue: QueueRepository,
        endActions: EndActionPort,
        scheduler: SchedulerPort,
        clock: Clock,
        processes: ProcessWatcherPort,
        templates: TemplateRepository,
        endActionSettings: EndActionSettingsRepository,
        fs: FileSystemPort,
    ): RunControlPort = PermissionEnforcement.protect(
        RunControlPort::class.java,
        RunControlService(autoUploaderService, uploadRoutine, watchPaths, events, queue, endActions, scheduler, clock, processes, templates, endActionSettings, fs),
    )

    /** For the random delay after the quota reset (analysis/04 3.2). */
    @Bean
    fun random(): RandomGenerator = RandomGenerator.getDefault()

    @Bean
    fun uploadRoutine(
        queue: QueueRepository,
        uploads: UploadPort,
        fs: FileSystemPort,
        scheduler: SchedulerPort,
        clock: Clock,
        random: RandomGenerator,
        events: EventBus,
        archiveService: ArchiveService,
        postUploadActions: PostUploadActions,
        notifications: NotificationService,
        playlistTasks: PlaylistTaskPort,
    ): UploadRoutine = UploadRoutine(queue, uploads, fs, scheduler, clock, random, events, archiveService, postUploadActions, notifications, playlistTasks = playlistTasks)

    /** PS8 P1: the upload step's playlist service, with the connection stored in the settings (PS7b). */
    @Bean
    fun playlistTaskPort(connection: PlaylistServiceConnectionPort): PlaylistTaskPort = ClientPlaylistTaskPort({
        when (val stored = (connection.clientSettings(CallerContext.LOCAL_DESKTOP) as? UseCaseResult.Success)?.value) {
            is PlaylistServiceClientSettings.Ready -> PlaylistServiceConnection(stored.address, stored.accessKey, stored.trustedFingerprint)
            else -> null
        }
    })

    @Bean
    fun postUploadActions(sessions: ScriptSessions, fs: FileSystemPort, rules: PathRules): PostUploadActions =
        PostUploadActions(sessions, MoveAfterUpload(fs, rules))

    /** The routine itself is a BandwidthLimitPort too; other adapters get this checked one. */
    @Bean
    @Primary
    fun bandwidthLimitPort(uploadRoutine: UploadRoutine): BandwidthLimitPort =
        PermissionEnforcement.protect(BandwidthLimitPort::class.java, uploadRoutine)

}
