package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.adapter.ui.templatebin.TemplateBinController
import ink.stroh.stfuok.adapter.ui.templatebin.TemplateBinDialogs
import ink.stroh.stfuok.adapter.ui.templatebin.TemplateBinModel
import ink.stroh.stfuok.core.port.inbound.TemplateBinPort
import ink.stroh.stfuok.adapter.persistence.DatabaseSettings
import ink.stroh.stfuok.adapter.ui.host.MainShell
import java.awt.GraphicsEnvironment
import ink.stroh.stfuok.instance.ShowRequests
import java.awt.Desktop
import java.awt.desktop.AppReopenedListener
import javafx.application.Platform
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import ink.stroh.stfuok.adapter.ui.SystemFolders
import ink.stroh.stfuok.adapter.ui.QuitModel
import ink.stroh.stfuok.adapter.ui.update.ReleaseNotesController
import ink.stroh.stfuok.adapter.ui.update.ReleaseNotesDialogs
import ink.stroh.stfuok.adapter.ui.update.ReleaseNotesModel
import ink.stroh.stfuok.adapter.ui.update.UpdateController
import ink.stroh.stfuok.adapter.ui.update.UpdateDialogs
import ink.stroh.stfuok.adapter.ui.update.UpdateModel
import ink.stroh.stfuok.adapter.ui.editvideo.EditVideoController
import ink.stroh.stfuok.adapter.ui.editvideo.EditVideoDialogs
import ink.stroh.stfuok.adapter.ui.editvideo.EditVideoModel
import ink.stroh.stfuok.adapter.ui.addvideos.AddVideosController
import ink.stroh.stfuok.adapter.ui.addvideos.AddVideosDialogs
import ink.stroh.stfuok.adapter.ui.addvideos.AddVideosModel
import ink.stroh.stfuok.adapter.ui.addvideos.SelectTemplateController
import ink.stroh.stfuok.adapter.ui.addvideos.SelectTemplateDialogs
import ink.stroh.stfuok.adapter.ui.archive.FxVideoFiles
import ink.stroh.stfuok.adapter.ui.run.ProcessesController
import ink.stroh.stfuok.adapter.ui.run.ProcessesDialogs
import ink.stroh.stfuok.adapter.ui.run.ProcessesModel
import ink.stroh.stfuok.adapter.ui.run.RunControlController
import ink.stroh.stfuok.adapter.ui.run.RunControlModel
import ink.stroh.stfuok.adapter.ui.archive.ArchiveController
import ink.stroh.stfuok.adapter.ui.archive.ArchiveListModel
import ink.stroh.stfuok.adapter.ui.archive.ArchiveRows
import ink.stroh.stfuok.adapter.ui.templates.TemplatesDialogs
import ink.stroh.stfuok.adapter.ui.playlists.PlaylistsController
import ink.stroh.stfuok.adapter.ui.playlists.PlaylistsDialogs
import ink.stroh.stfuok.adapter.ui.playlists.PlaylistsModel
import ink.stroh.stfuok.adapter.ui.starttimes.StartTimesController
import ink.stroh.stfuok.adapter.ui.starttimes.StartTimesDialogs
import ink.stroh.stfuok.adapter.ui.starttimes.StartTimesModel
import ink.stroh.stfuok.adapter.ui.templates.TemplatesController
import ink.stroh.stfuok.adapter.ui.templates.TemplateEditModel
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.adapter.ui.paths.PathsDialogs
import ink.stroh.stfuok.adapter.ui.paths.PathsDialogController
import ink.stroh.stfuok.adapter.ui.paths.PathEditModel
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.adapter.ui.paths.WatchPathPresenter
import ink.stroh.stfuok.adapter.ui.paths.PathsController
import ink.stroh.stfuok.adapter.ui.paths.PathListModel
import ink.stroh.stfuok.adapter.desktop.taskbar.SystemTaskbarProgress
import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.account.AccountModel
import ink.stroh.stfuok.adapter.ui.account.Browser
import ink.stroh.stfuok.adapter.ui.account.SignInController
import ink.stroh.stfuok.adapter.ui.account.SignInDialogs
import ink.stroh.stfuok.adapter.ui.account.SignInModel
import ink.stroh.stfuok.adapter.ui.account.SystemBrowser
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.BandwidthLimitPort
import ink.stroh.stfuok.adapter.ui.fx.FxExecutor
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.host.MainWindow
import ink.stroh.stfuok.adapter.ui.host.StageHostFrame
import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.QueueController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitModel
import ink.stroh.stfuok.adapter.ui.queue.QueueListModel
import ink.stroh.stfuok.adapter.ui.queue.UploadItemPresenter
import ink.stroh.stfuok.adapter.ui.settings.SettingsController
import ink.stroh.stfuok.adapter.ui.settings.SettingsDialogs
import ink.stroh.stfuok.adapter.ui.settings.SettingsModel
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.adapter.ui.playlistservice.PlaylistServiceNotSetUpController
import ink.stroh.stfuok.adapter.ui.playlistservice.PlaylistServiceWindows
import ink.stroh.stfuok.adapter.ui.playlistservice.SchedulerTicker
import ink.stroh.stfuok.adapter.ui.playlistservice.WindowBrowser
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.playlistservice.setup.ConnectedSetupQuestion
import ink.stroh.stfuok.playlistservice.setup.ServiceCommand
import ink.stroh.stfuok.playlistservice.setup.ServiceSetup
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceClientSettings
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.startup.ApplicationExit
import ink.stroh.stfuok.startup.DesktopUiStart
import ink.stroh.stfuok.startup.RunMode
import org.springframework.beans.factory.BeanFactory
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.beans.factory.config.ConfigurableBeanFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationListener
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Scope
import java.time.Clock
import java.util.concurrent.ExecutorService

/**
 * The desktop UI (spec/04, spec/12, DEC Q132-Q138): one UI language, the German base bundle, FXML views with
 * prototype controllers from this context, and the main window in its Swing host, opened when the app is ready.
 */
@Configuration(proxyBeanMethods = false)
class UiConfiguration {

    /**
     * The one place of the app's language, chosen at start from the setting or the system (DEC X3, Q241); a change
     * applies after a restart (Q137). Desktop notifications follow it, too.
     */
    @Bean
    fun uiLanguage(ui: ink.stroh.stfuok.core.port.outbound.UiSettingsRepository): UiLanguage =
        UiLanguage.atStart(ui.load().language, java.util.Locale.getDefault()).also { ink.stroh.stfuok.adapter.desktop.DesktopTexts.language = it.locale }

    /** Also the bundle of components that FXML creates without arguments (UiBundle). */
    @Bean
    fun uiMessages(language: UiLanguage): UiMessages = UiMessages.load(language, UiMessages.BASE_NAME).also { messages ->
        UiBundle.follow(messages)
        // Desktop notifications follow a switch, too (DEC X5, Q246).
        messages.onSwitch { ink.stroh.stfuok.adapter.desktop.DesktopTexts.language = it }
    }

    @Bean
    fun springControllers(beans: BeanFactory): SpringControllers = SpringControllers(beans)

    @Bean
    fun fxmlViews(messages: UiMessages, controllers: SpringControllers): FxmlViews = FxmlViews(messages, controllers = controllers)

    /** DEC W3: release notes at start, then the update check; once, not again after a language switch (DEC X5). */
    @Bean
    fun startSteps(releaseNotesDialogs: ReleaseNotesDialogs, updateDialogs: UpdateDialogs): ink.stroh.stfuok.adapter.ui.StartSteps =
        ink.stroh.stfuok.adapter.ui.StartSteps { owner ->
            releaseNotesDialogs.atStart(owner)
            updateDialogs.start(owner)
        }

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun mainController(
        accounts: AccountPort,
        events: EventPort,
        messages: UiMessages,
        start: DesktopUiStart,
        signInDialogs: SignInDialogs,
        settingsDialogs: SettingsDialogs,
        pathsDialogs: PathsDialogs,
        templatesDialogs: TemplatesDialogs,
        playlistsDialogs: PlaylistsDialogs,
        playlistServiceWindows: PlaylistServiceWindows,
        templateBinDialogs: TemplateBinDialogs,
        browser: Browser,
        releaseNotesDialogs: ReleaseNotesDialogs,
        shortcutsDialogs: ink.stroh.stfuok.adapter.ui.shortcuts.ShortcutsDialogs,
        startSteps: ink.stroh.stfuok.adapter.ui.StartSteps,
        runs: RunControlPort,
        environment: org.springframework.core.env.Environment,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): MainController = MainController(
        AccountModel(accounts, events, messages, core, FxExecutor()),
        signIn = signInDialogs::open,
        browser = browser,
        exit = start::closeRequested,
        settings = settingsDialogs::open,
        paths = pathsDialogs::open,
        templates = templatesDialogs::open,
        templateBin = templateBinDialogs::open,
        playlists = playlistsDialogs::open,
        playlistService = playlistServiceWindows::open,
        releaseNotes = releaseNotesDialogs::onDemand,
        shortcuts = shortcutsDialogs::open,
        started = startSteps::run,
        quitting = QuitModel(runs, core, FxExecutor()),
        logs = { failed -> SystemFolders().open(logsFolder(environment), failed) },
    )

    /** KB3 part E, DEC Q344 a: the overview "Tastenkürzel" (Hilfe / Support, F1). */
    @Bean
    fun shortcutsDialogs(views: FxmlViews, messages: UiMessages): ink.stroh.stfuok.adapter.ui.shortcuts.ShortcutsDialogs =
        ink.stroh.stfuok.adapter.ui.shortcuts.ShortcutsDialogs(views, messages)

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun shortcutsController(): ink.stroh.stfuok.adapter.ui.shortcuts.ShortcutsController = ink.stroh.stfuok.adapter.ui.shortcuts.ShortcutsController()

    /** Owner request, DEC Q175, Q237, Q238: one model per template recycle bin dialog. */
    @Bean
    fun templateBinDialogs(
        views: FxmlViews,
        messages: UiMessages,
        accounts: AccountPort,
        bin: TemplateBinPort,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): TemplateBinDialogs = TemplateBinDialogs(views, messages, { TemplateBinModel(accounts, bin, messages, clock.zone, core, FxExecutor()) })

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun templateBinController(): TemplateBinController = TemplateBinController()

    /** The folder of the app's log file (DEC Q112). */
    private fun logsFolder(environment: org.springframework.core.env.Environment): java.nio.file.Path =
        environment.getProperty("logging.file.path")?.let { java.nio.file.Path.of(it) }
            ?: environment.getProperty("logging.file.name")?.let { java.nio.file.Path.of(it).toAbsolutePath().parent }
            ?: java.nio.file.Path.of("logs").toAbsolutePath()

    /** DEC W3, Q224: the release notes in a web view; links in the system browser. */
    @Bean
    fun releaseNotesDialogs(
        views: FxmlViews,
        messages: UiMessages,
        updates: UpdatePort,
        browser: Browser,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): ReleaseNotesDialogs = ReleaseNotesDialogs(views, messages, { ReleaseNotesModel(updates, messages, core, FxExecutor()) }, { browser.open(it) {} })

    /** DEC W3: the update check at start and its offer; the hand-over closes the app like "Beenden". */
    @Bean
    fun updateDialogs(
        views: FxmlViews,
        messages: UiMessages,
        updates: UpdatePort,
        runs: RunControlPort,
        events: EventPort,
        browser: Browser,
        start: DesktopUiStart,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): UpdateDialogs = UpdateDialogs(
        views, messages, UpdateModel(updates, runs, events, messages, core, FxExecutor()),
        browser = { browser.open(it) {} },
        exit = start::closeRequested,
    )

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun updateController(): UpdateController = UpdateController()

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun releaseNotesController(): ReleaseNotesController = ReleaseNotesController()

    /** DEC O5: the system browser, for the sign-in address and the channel link. */
    @Bean
    fun browser(): Browser = SystemBrowser()

    /** DEC Q147, O6: one dialog per sign-in, its model calls the ports on the core executor. */
    @Bean
    fun signInDialogs(
        views: FxmlViews,
        messages: UiMessages,
        accounts: AccountPort,
        events: EventPort,
        browser: Browser,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): SignInDialogs = SignInDialogs(views, messages, { kind -> SignInModel(kind, accounts, events, messages, core, FxExecutor(), browser) })

    /** DEC Q161, T6: one model per paths dialog, calling the ports on the core executor. */
    @Bean
    fun pathsDialogs(
        views: FxmlViews,
        messages: UiMessages,
        accounts: AccountPort,
        watchPaths: WatchPathPort,
        templates: TemplatePort,
        autoUploader: AutoUploaderPort,
        runs: RunControlPort,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): PathsDialogs = PathsDialogs(views, messages, {
        PathEditModel(accounts, watchPaths, templates, autoUploader, runs, WatchPathPresenter(messages, clock.zone), messages, core, FxExecutor())
    })

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun pathsDialogController(): PathsDialogController = PathsDialogController()

    /** DEC Q171: one model per templates window, calling the ports on the core executor. */
    @Bean
    fun templatesDialogs(
        views: FxmlViews,
        messages: UiMessages,
        accounts: AccountPort,
        templates: TemplatePort,
        catalog: CategoryLanguagePort,
        playlists: PlaylistPort,
        playlistService: PlaylistServiceConnectionPort,
        @Qualifier("coreExecutor") core: ExecutorService,
        legacyCSharp: LegacyCSharpSupportPort,
    ): TemplatesDialogs = TemplatesDialogs(views, messages, {
        TemplateEditModel(
            accounts, templates, catalog, playlists, messages, core, FxExecutor(),
            playlistServiceReady = {
                (playlistService.clientSettings(CallerContext.LOCAL_DESKTOP) as? UseCaseResult.Success)?.value is PlaylistServiceClientSettings.Ready
            },
            legacyCSharpSupport = legacyCSharp,
            windows = WINDOWS,
        )
    })

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun templatesController(): TemplatesController = TemplatesController()

    /** DEC Q193: one model per playlists dialog, calling the ports on the core executor; dates in the clock's zone. */
    @Bean
    fun playlistsDialogs(
        views: FxmlViews,
        messages: UiMessages,
        accounts: AccountPort,
        playlists: PlaylistPort,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): PlaylistsDialogs = PlaylistsDialogs(views, messages, { PlaylistsModel(accounts, playlists, messages, clock.zone, core, FxExecutor()) })

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun playlistsController(): PlaylistsController = PlaylistsController()

    /**
     * PS7b P7, DEC Q272, Q289: the playlist service window inside stfu-ok. Its client calls run on virtual threads (the
     * window keeps them in order), the refresh on stfu-ok's scheduler; the settings dialog is looked up when needed.
     */
    @Bean
    fun playlistServiceWindows(
        connection: PlaylistServiceConnectionPort,
        messages: UiMessages,
        views: FxmlViews,
        @Qualifier("coreExecutor") core: ExecutorService,
        scheduler: SchedulerPort,
        clock: Clock,
        settingsDialogs: ObjectProvider<SettingsDialogs>,
    ): PlaylistServiceWindows = PlaylistServiceWindows(
        connection = connection,
        messages = messages,
        views = views,
        core = core,
        fx = FxExecutor(),
        worker = { Thread.ofVirtual().name("stfu-ok-playlistservice").start(it) },
        waiter = { Thread.ofVirtual().name("stfu-ok-playlistservice-sign-in").start(it) },
        zone = clock.zone,
        ticker = SchedulerTicker(scheduler),
        browser = WindowBrowser()::open,
        openSettings = { owner -> settingsDialogs.getObject().open(owner) },
        setupQuestion = playlistServiceSetupQuestion(),
        askSetup = { question, choices ->
            val buttons = choices.map { javafx.scene.control.ButtonType(it) }
            val chosen = javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION, question, *buttons.toTypedArray())
                .apply { headerText = null; title = messages.text("playlistService.window.title") }.showAndWait().orElse(null)
            chosen?.let { ConnectedSetupQuestion.Choice.entries.getOrNull(buttons.indexOf(it)) }
        },
        tellSetup = { text -> javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING, text, javafx.scene.control.ButtonType.OK).show() },
    )

    /**
     * PS9 item 20: the service JAR next to stfu-ok's (same release, Q293), the service's default folder; null when
     * stfu-ok does not run from a JAR or the service JAR is not there (then nothing is asked).
     */
    private fun playlistServiceSetupQuestion(): ConnectedSetupQuestion? {
        val own = runCatching { java.nio.file.Path.of(UiConfiguration::class.java.protectionDomain.codeSource.location.toURI()) }.getOrNull() ?: return null
        val jar = own.resolveSibling("stfu-ok-playlistservice.jar").takeIf { java.nio.file.Files.isRegularFile(it) } ?: return null
        val os = System.getProperty("os.name")
        val folder = ink.stroh.stfuok.folders.ApplicationDataDirectory.of(os, System.getProperty("user.home"), System.getenv()).resolve("stfu-ok-playlistservice")
        val java = java.nio.file.Path.of(System.getProperty("java.home"), "bin", if (os.lowercase().startsWith("windows")) "javaw.exe" else "java")
        return ConnectedSetupQuestion(ServiceSetup.forThisComputer(), ServiceCommand(java.toString(), jar.toString(), folder.toString()))
    }

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun playlistServiceNotSetUpController(): PlaylistServiceNotSetUpController = PlaylistServiceNotSetUpController()

    /** DEC Q185: one model per start-times dialog, calling the ports on the core executor; F9's start control opens it. */
    @Bean
    fun startTimesDialogs(
        views: FxmlViews,
        messages: UiMessages,
        runs: RunControlPort,
        accounts: AccountPort,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): StartTimesDialogs = StartTimesDialogs(views, messages, { StartTimesModel(runs, accounts, messages, clock, core, FxExecutor()) })

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun startTimesController(): StartTimesController = StartTimesController()

    /** AC4b P1, P2 (DEC X11): the chosen "Darstellung", read at the start and set by the settings; the palette follows it. */
    @Bean
    fun appearanceChoice(): javafx.beans.property.ObjectProperty<ink.stroh.stfuok.keys.Palettes.Choice> =
        javafx.beans.property.SimpleObjectProperty(ink.stroh.stfuok.keys.Palettes.Choice.SYSTEM)

    /** DEC Q151, P6, P7: one model per settings dialog, calling the settings port on the core executor. */
    @Bean
    fun settingsDialogs(
        views: FxmlViews,
        messages: UiMessages,
        settings: SettingsPort,
        updates: UpdatePort,
        playlistService: PlaylistServiceConnectionPort,
        @Qualifier("coreExecutor") core: ExecutorService,
        playlistServiceWindows: ObjectProvider<PlaylistServiceWindows>,
        shell: ObjectProvider<MainShell>,
        appearanceChoice: javafx.beans.property.ObjectProperty<ink.stroh.stfuok.keys.Palettes.Choice>,
        legacyCSharp: LegacyCSharpSupportPort,
    ): SettingsDialogs = SettingsDialogs(
        views,
        messages,
        { SettingsModel(settings, updates, playlistService, messages, core, FxExecutor(), legacyCSharpSupport = legacyCSharp, windows = WINDOWS) },
        connectionChanged = { playlistServiceWindows.getObject().connectionChanged() },
        trayChanged = { noTray -> shell.getObject().let { main -> Platform.runLater { main.trayChanged(noTray) } } },
        appearanceChanged = { appearance -> appearanceChoice.set(ink.stroh.stfuok.keys.Palettes.Choice.valueOf(appearance.name)) },
    )

    /** The settings dialog's controller; the dialog hands it its model. */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun settingsController(): SettingsController = SettingsController()

    /** The sign-in dialog's controller; the dialog hands it the model of its sign-in. */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun signInController(): SignInController = SignInController()

    /** The queue view (DEC Q144): its list model calls the ports on the core executor, the UI on the JavaFX thread. */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun queueController(
        queue: QueuePort,
        events: EventPort,
        messages: UiMessages,
        clock: Clock,
        editVideoDialogs: EditVideoDialogs,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): QueueController =
        QueueController(
            QueueListModel(queue, events, UploadItemPresenter(messages, clock), messages, core, FxExecutor()), messages,
            editDetails = editVideoDialogs::open,
        )

    /** DEC W2: one model per edit-video dialog, ports on the core executor. */
    @Bean
    fun editVideoDialogs(
        views: FxmlViews,
        messages: UiMessages,
        accounts: AccountPort,
        queue: QueuePort,
        catalog: CategoryLanguagePort,
        playlists: PlaylistPort,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): EditVideoDialogs = EditVideoDialogs(
        views, messages, { EditVideoModel(accounts, queue, catalog, playlists, messages, clock.zone, core, FxExecutor()) },
    )

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun editVideoController(): EditVideoController = EditVideoController()

    /** The speed limit row under the queue (DEC Q152, S1): the checked port, called on the core executor. */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun speedLimitController(
        bandwidthLimits: BandwidthLimitPort,
        messages: UiMessages,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): SpeedLimitController = SpeedLimitController(SpeedLimitModel(bandwidthLimits, messages, core, FxExecutor()))

    /** The tab "Zu überwachende Pfade" (DEC Q161): ports called on the core executor, times in the clock's zone. */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun pathsController(
        accounts: AccountPort,
        watchPaths: WatchPathPort,
        templates: TemplatePort,
        autoUploader: AutoUploaderPort,
        events: EventPort,
        messages: UiMessages,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): PathsController = PathsController(
        PathListModel(accounts, watchPaths, templates, autoUploader, events, WatchPathPresenter(messages, clock.zone), core, FxExecutor()),
    )

    /** DEC Q212: one model per dialog "Prozesse wählen", calling the run control port on the core executor. */
    @Bean
    fun processesDialogs(
        views: FxmlViews,
        messages: UiMessages,
        runs: RunControlPort,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): ProcessesDialogs = ProcessesDialogs(views, messages, { ProcessesModel(runs, core, FxExecutor()) })

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun processesController(): ProcessesController = ProcessesController()

    /** The run controls of the queue tab (DEC Q205-Q214, U1-U6): ports on the core executor, times in the clock's zone. */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun runControlController(
        accounts: AccountPort,
        runs: RunControlPort,
        queue: QueuePort,
        events: EventPort,
        messages: UiMessages,
        clock: Clock,
        startTimesDialogs: StartTimesDialogs,
        processesDialogs: ProcessesDialogs,
        addVideosDialogs: AddVideosDialogs,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): RunControlController = RunControlController(
        RunControlModel(accounts, runs, queue, events, messages, clock.zone, core, FxExecutor()),
        startTimes = startTimesDialogs::open,
        processes = processesDialogs::open,
        addVideos = addVideosDialogs::open,
    )

    /** DEC Q1, W1: one model per add-videos dialog, ports on the core executor; "T" opens the template choice (old W4). */
    @Bean
    fun addVideosDialogs(
        views: FxmlViews,
        messages: UiMessages,
        accounts: AccountPort,
        manualUploads: ManualUploadPort,
        templates: TemplatePort,
        catalog: CategoryLanguagePort,
        playlists: PlaylistPort,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): AddVideosDialogs {
        val selectTemplate = SelectTemplateDialogs(views, messages)
        return AddVideosDialogs(
            views, messages,
            { AddVideosModel(accounts, manualUploads, templates, catalog, playlists, messages, clock.zone, core, FxExecutor()) },
            FxVideoFiles(),
            chooseTemplate = selectTemplate::open,
        )
    }

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun addVideosController(): AddVideosController = AddVideosController()

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun selectTemplateController(): SelectTemplateController = SelectTemplateController()

    /** The archive tab (DEC Q198-Q204): ports called on the core executor, dates in the clock's zone. */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun archiveController(
        accounts: AccountPort,
        archive: ArchivePort,
        events: EventPort,
        messages: UiMessages,
        clock: Clock,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): ArchiveController = ArchiveController(
        ArchiveListModel(accounts, archive, events, messages, ArchiveRows(clock.zone), core, FxExecutor()),
    )

    @Bean
    fun desktopUiStart(
        runMode: RunMode,
        @Value("\${stfuok.ui.enabled:true}") enabled: Boolean,
        window: ObjectProvider<MainWindow>,
        shell: ObjectProvider<MainShell>,
        settings: SettingsPort,
        exit: ApplicationExit,
        appearanceChoice: javafx.beans.property.ObjectProperty<ink.stroh.stfuok.keys.Palettes.Choice>,
    ): DesktopUiStart = DesktopUiStart(
        runMode == RunMode.DESKTOP && enabled,
        {
            window.getObject().open()
            // AC4 P1, P3, AC4b P2: the palette for the stored "Darstellung" and the system (Windows' high contrast wins)
            // on every window of the app; JavaFX runs once the main window opened.
            val stored = (settings.settings(CallerContext.LOCAL_DESKTOP) as? UseCaseResult.Success)?.value?.appearance
            Platform.runLater {
                stored?.let { appearanceChoice.set(ink.stroh.stfuok.keys.Palettes.Choice.valueOf(it.name)) }
                ink.stroh.stfuok.keys.Palettes.install(ink.stroh.stfuok.keys.Palettes.forChoice(appearanceChoice))
                // AC4 P4: at 200 % a window's content scrolls instead of being cut.
                ink.stroh.stfuok.keys.Reflow.install()
                // BUG5a: no window opens larger than the usable area of its screen.
                ink.stroh.stfuok.keys.FitToScreen.install()
            }
            // KB4 P3: the tray icon from the start, unless "Kein Tray-Symbol sichtbar" is on.
            val noTray = (settings.settings(CallerContext.LOCAL_DESKTOP) as? UseCaseResult.Success)?.value?.noVisibleTray == true
            val main = shell.getObject()
            Platform.runLater { main.start(noTray) }
        },
        exit::exit,
        Thread.ofPlatform().name("stfu-ok-exit").factory(),
    )

    /** The main window; closing it is decided by the shell (KB4 P4); the shown window carries the taskbar progress on Windows (DEC G2). */
    @Bean(destroyMethod = "close")
    fun mainWindow(messages: UiMessages, views: FxmlViews, taskbar: SystemTaskbarProgress, shell: ObjectProvider<MainShell>): MainWindow =
        MainWindow(messages, views, StageHostFrame(onShown = taskbar::attach)) { shell.getObject().closeRequested() }.also { window ->
            // DEC Q229, Q230, X2: a new start and the macOS Dock bring the hidden window back.
            ShowRequests.PROCESS.bind(window::bringBack)
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_EVENT_REOPENED)) {
                Desktop.getDesktop().addAppEventListener(AppReopenedListener { window.bringBack() })
            }
        }

    /**
     * KB4 P3, P4 (DEC X8, Q271 a, Q345 a): the tray icon with its menu and what closing the main window does. The menu's
     * entries run on the JavaFX thread; the shell works there too, where the Stage reports the close and the hint and the
     * question show as JavaFX dialogs (AC2c P4). Lazy: only
     * the desktop UI creates it (its run model follows the events on the JavaFX thread, which a headless context lacks).
     */
    @Bean(destroyMethod = "close")
    @org.springframework.context.annotation.Lazy
    fun mainShell(
        messages: UiMessages,
        window: MainWindow,
        appTray: ink.stroh.stfuok.tray.SystemAppTray,
        start: DesktopUiStart,
        accounts: AccountPort,
        runs: RunControlPort,
        queue: QueuePort,
        events: EventPort,
        clock: Clock,
        database: DatabaseSettings,
        @Qualifier("coreExecutor") core: ExecutorService,
    ): MainShell {
        val model = ink.stroh.stfuok.adapter.ui.run.RunControlModel(accounts, runs, queue, events, messages, clock.zone, core, FxExecutor())
        val quitting = QuitModel(runs, core, FxExecutor())
        val quit = {
            Platform.runLater {
                quitting.quit(ask = {
                    ink.stroh.stfuok.keys.Questions.yesNo(
                        Alert.AlertType.WARNING, messages.text("main.quit.title"), messages.text("main.quit.question"),
                        messages.text("main.quit.yes"), messages.text("main.quit.no"),
                    ).ask()
                }, exit = start::closeRequested)
            }
        }
        val menu = ink.stroh.stfuok.adapter.ui.host.AppTrayMenu(messages, model, open = window::bringBack, quit = quit)
        val entries = { menu.entries().map { entry -> ink.stroh.stfuok.tray.TrayEntry(entry.label, entry.enabled) { Platform.runLater(entry.action) } } }
        val dialogs = ink.stroh.stfuok.adapter.ui.host.CloseDialogs(messages)
        val shell = MainShell(
            appTray, entries, { messages.text("main.title") }, { !GraphicsEnvironment.isHeadless() },
            show = window::bringBack, hide = window::hide, quit = quit,
            folder = database.sqliteFile.toAbsolutePath().parent, hint = { messages.text("main.background.text") },
            question = { messages.text("main.close.question") },
            tell = dialogs::tell, ask = dialogs::ask,
        )
        // The menu follows the run state (texts and enabling).
        listOf(model.allText, model.canStopQueue, model.canStopAutoUploader, model.canAll, model.canStartQueue, model.canStartAutoUploader)
            .forEach { it.addListener { _, _, _ -> appTray.refreshMenu() } }
        model.start()
        return shell
    }

    @Bean
    fun desktopUiReady(start: DesktopUiStart): ApplicationListener<ApplicationReadyEvent> = ApplicationListener { start.ready() }
}

/** CS6 P2, P9 (DEC Q362): Legacy C# Support's controls only on Windows. */
private val WINDOWS = System.getProperty("os.name").startsWith("Windows")
