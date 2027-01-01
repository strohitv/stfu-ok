package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.notifications.DesktopChoice
import ink.stroh.stfuok.adapter.desktop.SystemDesktopNotifications
import ink.stroh.stfuok.adapter.desktop.taskbar.SystemTaskbarProgress
import ink.stroh.stfuok.adapter.desktop.taskbar.TaskbarChoice
import ink.stroh.stfuok.adapter.filesystem.NioFileSystem
import ink.stroh.stfuok.adapter.system.ProcessHandleWatcher
import ink.stroh.stfuok.adapter.updater.Ed25519UpdateVerifier
import ink.stroh.stfuok.adapter.updater.GitHubReleaseSource
import ink.stroh.stfuok.adapter.updater.HelperUpdateInstaller
import ink.stroh.stfuok.adapter.updater.HttpUpdateDownloader
import ink.stroh.stfuok.adapter.updater.ResourceReleaseNotes
import ink.stroh.stfuok.adapter.persistence.DatabaseSettings
import ink.stroh.stfuok.adapter.system.EndCommandRunner
import ink.stroh.stfuok.adapter.persistence.JdbcEndActionSettingsRepository
import ink.stroh.stfuok.adapter.system.SystemEndActions
import ink.stroh.stfuok.adapter.filesystem.watch.NativeDirectoryChangeSource
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.BandwidthLimit
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.Version
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.AddToArchive
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.ArchiveQuery
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.BandwidthLimitPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.ConfirmDraft
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.InstallUpdate
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.MarkAllAsUploaded
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import ink.stroh.stfuok.core.port.inbound.ResultCategory
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.UpdateInstallation
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.testkit.FakeCategoryLanguageSource
import ink.stroh.stfuok.testkit.FakePlaylistSource
import ink.stroh.stfuok.testkit.FakeProcessWatcher
import ink.stroh.stfuok.testkit.FakeReleaseSource
import ink.stroh.stfuok.testkit.FakeTaskbarProgress
import ink.stroh.stfuok.testkit.FakeUpdateAdapters
import ink.stroh.stfuok.testkit.FakeUploadPort
import ink.stroh.stfuok.testkit.HeadlessTestClient
import ink.stroh.stfuok.testkit.InMemoryFileSystem
import ink.stroh.stfuok.testkit.TestAccounts
import ink.stroh.stfuok.testkit.orFail
import org.junit.jupiter.api.BeforeAll
import org.springframework.beans.factory.ObjectProvider
import org.springframework.context.ApplicationContext
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.core.env.Environment
import java.awt.GraphicsEnvironment
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit
import javax.sql.DataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The full application context starts without a display, with fake outbound adapters, and use cases work (spec/10 rule 2). */
@SpringBootTest
@Import(FakeOutboundAdapters::class)
class HeadlessStartupIT {

    companion object {
        @JvmStatic
        @BeforeAll
        fun runWithoutDisplay() {
            System.setProperty("java.awt.headless", "true")
        }
    }

    private val caller = CallerContext.LOCAL_DESKTOP

    @Autowired
    lateinit var watchPaths: ObjectProvider<WatchPathPort>

    @Autowired
    lateinit var eventPort: EventPort

    @Autowired
    lateinit var templates: ObjectProvider<TemplatePort>

    @Autowired
    lateinit var queues: ObjectProvider<QueuePort>

    @Autowired
    lateinit var archives: ObjectProvider<ArchivePort>

    @Autowired
    lateinit var autoUploaders: ObjectProvider<AutoUploaderPort>

    @Autowired
    lateinit var fileSystem: FileSystemPort

    @Autowired
    lateinit var routines: ObjectProvider<UploadRoutine>

    @Autowired
    lateinit var uploadPort: UploadPort

    @Autowired
    lateinit var context: ApplicationContext

    @Autowired
    lateinit var bandwidthLimits: ObjectProvider<BandwidthLimitPort>

    @Autowired
    lateinit var runControls: ObjectProvider<RunControlPort>

    @Autowired
    lateinit var processWatchers: ObjectProvider<ProcessWatcherPort>

    @Autowired
    lateinit var playlistPorts: ObjectProvider<PlaylistPort>

    @Autowired
    lateinit var playlistSources: ObjectProvider<PlaylistSourcePort>

    @Autowired
    lateinit var categoryLanguagePorts: ObjectProvider<CategoryLanguagePort>

    @Autowired
    lateinit var categoryLanguageSources: ObjectProvider<CategoryLanguageSourcePort>

    @Autowired
    lateinit var taskbars: ObjectProvider<TaskbarProgressPort>

    @Autowired
    lateinit var manualUploads: ObjectProvider<ManualUploadPort>

    @Autowired
    lateinit var dataSources: ObjectProvider<DataSource>

    @Autowired
    lateinit var updates: ObjectProvider<UpdatePort>

    @Autowired
    lateinit var releaseSource: ReleaseSource

    @Autowired
    lateinit var updateAdapters: FakeUpdateAdapters

    @Autowired
    lateinit var environment: Environment

    @Test
    fun useCasesCanBeCalledInAHeadlessContextWithFakeOutboundAdapters() {
        assertTrue(GraphicsEnvironment.isHeadless())
        val port = assertNotNull(watchPaths.ifAvailable, "no WatchPathPort in the application context")

        val added = port.add(caller, AddWatchPath(TestAccounts.A.id, "/videos", TemplateId(1))).orFail()

        assertEquals(listOf(added), port.list(caller, TestAccounts.A.id).orFail())
    }

    /** DEC Q160: the template list of the paths view comes from the context; the seeded template of A has no name. */
    @Test
    fun theTemplateListCanBeUsedInTheContext() {
        val port = assertNotNull(templates.ifAvailable, "no TemplatePort in the application context")

        assertEquals(listOf(TemplateSummary(TemplateId(1), "")), port.list(caller, TestAccounts.A.id).orFail())
    }

    /** DEC Q167, Q168: templates are created, changed and moved to the recycle bin through the context's database. */
    @Test
    fun templatesCanBeChangedAndBinnedInTheContext() {
        val port = assertNotNull(templates.ifAvailable, "no TemplatePort in the application context")
        val created = port.create(caller, ink.stroh.stfuok.core.port.inbound.CreateTemplate(TestAccounts.B.id, "Kontext")).orFail()

        val changed = port.update(caller, created.copy(title = "Teil <nummer>")).orFail()
        port.remove(caller, created.id).orFail()

        assertEquals("Teil <nummer>", changed.title)
        assertNotNull(port.template(caller, created.id).orFail().removedAt)
        assertTrue(port.list(caller, TestAccounts.B.id).orFail().none { it.id == created.id })
    }

    /** DEC Q175, F14: a binned template is deleted for good through the database; its path falls back to the empty template. */
    @Test
    fun aBinnedTemplateIsDeletedForGoodInTheContext() {
        val port = assertNotNull(templates.ifAvailable, "no TemplatePort in the application context")
        val bin = context.getBean(ink.stroh.stfuok.core.port.inbound.TemplateBinPort::class.java)
        val created = port.create(caller, ink.stroh.stfuok.core.port.inbound.CreateTemplate(TestAccounts.B.id, "Wegwerf")).orFail()
        val path = watchPaths.getObject().add(caller, AddWatchPath(TestAccounts.B.id, "/videos/wegwerf", created.id)).orFail()
        port.remove(caller, created.id).orFail()

        val listed = bin.binned(caller, TestAccounts.B.id).orFail().map { it.name }
        bin.deleteForever(caller, created.id).orFail()

        assertTrue("Wegwerf" in listed)
        assertTrue(port.template(caller, created.id) is UseCaseResult.Failure)
        assertEquals(TemplateId(0), watchPaths.getObject().list(caller, TestAccounts.B.id).orFail().single { it.id == path.id }.templateId)
    }

    @Test
    fun theQueueCanBeUsedInTheContext() {
        val port = assertNotNull(queues.ifAvailable, "no QueuePort in the application context")

        val added = port.enqueue(caller, Enqueue("/videos/queued-in-context.mp4", FakeOutboundAdapters.TEMPLATE_OF_A.id)).orFail()

        assertTrue(added in port.list(caller, QueueQuery()).orFail().items)
    }

    /** spec/08: the taskbar service follows the queue in the context (headless: a fake taskbar for now). */
    @Test
    fun theTaskbarFollowsTheQueueInTheContext() {
        val taskbar = taskbars.getObject() as FakeTaskbarProgress
        val calls = taskbar.calls.size

        queues.getObject().enqueue(caller, Enqueue("/videos/taskbar-in-context.mp4", FakeOutboundAdapters.TEMPLATE_OF_A.id)).orFail()

        assertTrue(taskbar.calls.size > calls || taskbar.state != null, "the taskbar was not updated")
    }

    @Test
    fun theArchiveCanBeUsedInTheContext() {
        val port = assertNotNull(archives.ifAvailable, "no ArchivePort in the application context")

        val added = port.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/archived-in-context.mp4"))).orFail()

        assertTrue(added.single() in port.list(caller, ArchiveQuery()).orFail().items)
    }

    @Test
    fun theAutoUploaderCanBeUsedInTheContext() {
        val port = assertNotNull(autoUploaders.ifAvailable, "no AutoUploaderPort in the application context")
        val fs = fileSystem as InMemoryFileSystem
        fs.directory("/marked")
        fs.file("/marked/old.mp4")
        val directory = watchPaths.getObject().add(caller, AddWatchPath(TestAccounts.A.id, "/marked", TemplateId(1))).orFail()

        val archived = port.markAllAsUploaded(caller, MarkAllAsUploaded(directory.id)).orFail()

        assertEquals(listOf("/marked/old.mp4"), archived.map { it.videoFile })
    }

    @Test
    fun runControlCanBeUsedInTheContext() {
        val port = assertNotNull(runControls.ifAvailable, "no RunControlPort in the application context")
        (processWatchers.getObject() as FakeProcessWatcher).start(5, "obs")

        val programs = port.programs(caller).orFail()
        val started = port.startQueue(caller, StartQueue()).orFail()
        val stopped = port.stop(caller).orFail()

        assertEquals(listOf("obs"), programs.map { it.name })
        assertEquals(listOf(RunState.QUEUE_ONLY, RunState.STOPPED), listOf(started.state, stopped.state))
    }

    /** spec/11, DEC Q67-Q72: the repositories use a SQLite file, migrated from the vendor's folder. */
    @Test
    fun theContextUsesAMigratedSqliteFile() {
        val dataSource = assertNotNull(dataSources.ifAvailable, "no DataSource in the application context")
        val (url, version) = dataSource.connection.use { connection ->
            connection.metaData.url to connection.createStatement().use { statement ->
                statement.executeQuery("SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank DESC LIMIT 1").use { it.next(); it.getString(1) }
            }
        }

        assertTrue(url.startsWith("jdbc:sqlite:") && "target/it-db/" in url, "unexpected database $url")
        assertEquals("16", version)
    }

    /** ADD 10, DEC Q61-Q66, J1: the Updater checks against the version of the build and hands an update over. */
    @Test
    fun theUpdaterInstallsANewerReleaseInTheContext() {
        val port = assertNotNull(updates.ifAvailable, "no UpdatePort in the application context")
        val installedVersion = environment.getProperty("stfuok.version")
        val installed = assertNotNull(installedVersion?.let(Version::parse), "the build version is no version: $installedVersion")
        val newer = "v${installed.major + 1}.0.0"
        (releaseSource as FakeReleaseSource).releases += FakeReleaseSource.release(newer)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        val offer = assertNotNull(port.check(reader).orFail())
        val refused = port.install(reader, InstallUpdate(offer.version))
        val installation = port.install(caller, InstallUpdate(offer.version)).orFail()

        assertEquals(newer.removePrefix("v"), offer.version)
        assertEquals(ErrorCode.PERMISSION_DENIED, (refused as UseCaseResult.Failure).error.code)
        assertEquals(UpdateInstallation.DOWNLOADING, installation)
        assertEquals("install /downloads/$newer.msi", updateAdapters.calls.last())
    }

    /** analysis/02 U11-U14, DEC Q56: a video added by hand is prepared, confirmed, and uploaded once the queue starts. */
    @Test
    fun aVideoAddedByHandIsUploadedInTheContext() {
        val port = assertNotNull(manualUploads.ifAvailable, "no ManualUploadPort in the application context")
        (fileSystem as InMemoryFileSystem).file("/manual/a.mp4")
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))
        val uploads = uploadPort as FakeUploadPort

        val draft = port.prepare(caller, PrepareVideos(TestAccounts.A.id, listOf("/manual/a.mp4"))).orFail().drafts.single()
        port.confirm(caller, listOf(ConfirmDraft(draft.id, draft.details.copy(title = "Von Hand"), draft.notifications))).orFail()
        runControls.getObject().startQueue(caller, StartQueue()).orFail()
        repeat(20) { if (uploads.running != null) uploads.finish(StepOutcome.Succeeded("vid-manual")) }
        runControls.getObject().stop(caller).orFail()

        assertTrue(archives.getObject().list(caller, ArchiveQuery()).orFail().items.any { it.videoFile == "/manual/a.mp4" })
        assertTrue(port.prepare(reader, PrepareVideos(TestAccounts.A.id, listOf("/manual/a.mp4"))) is UseCaseResult.Failure)
    }

    /** DEC Q252, Q253: an edit during the upload succeeds (progress keeps the version) and the entry stays after success. */
    @Test
    fun anUploadCanBeEditedWhileItRunsAndStaysInTheQueue() {
        val routine = assertNotNull(routines.ifAvailable, "no UploadRoutine in the application context")
        (fileSystem as InMemoryFileSystem).file("/upload/edited.mp4")
        val queued = queues.getObject().enqueue(caller, Enqueue("/upload/edited.mp4", FakeOutboundAdapters.TEMPLATE_OF_A.id)).orFail()
        val uploads = uploadPort as FakeUploadPort

        routine.start()
        val version = queues.getObject().entry(caller, queued.id).orFail().version
        uploads.progress(1024, "session-edited")
        val edited = queues.getObject().editDetails(caller, ink.stroh.stfuok.core.port.inbound.EditDetails(queued.id, version, queued.details.copy(title = "Neu"))).orFail()
        uploads.finish(StepOutcome.Succeeded("vid-edited"))
        while (uploads.running?.videoFile == "/upload/edited.mp4") uploads.finish(StepOutcome.Succeeded())
        routine.stop()

        assertEquals("Neu", edited.details.title)
        assertEquals(ink.stroh.stfuok.core.domain.JobState.SUCCESSFUL, queues.getObject().entry(caller, queued.id).orFail().state)
    }

    @Test
    fun theUploadRoutineRunsAQueuedJobInTheContext() {
        val routine = assertNotNull(routines.ifAvailable, "no UploadRoutine in the application context")
        (fileSystem as InMemoryFileSystem).file("/upload/a.mp4")
        queues.getObject().enqueue(caller, Enqueue("/upload/a.mp4", FakeOutboundAdapters.TEMPLATE_OF_A.id)).orFail()
        val uploads = uploadPort as FakeUploadPort

        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-context"))
        uploads.finish(StepOutcome.Succeeded())
        routine.stop()

        assertTrue(archives.getObject().list(caller, ArchiveQuery()).orFail().items.any { it.videoFile == "/upload/a.mp4" })
    }

    @Test
    fun playlistsCanBeRefreshedAndReadInTheContext() {
        val port = assertNotNull(playlistPorts.ifAvailable, "no PlaylistPort in the application context")
        val playlists = listOf(Playlist("PL-context", "Im Kontext", null))
        (playlistSources.getObject() as FakePlaylistSource).playlists[TestAccounts.A.id] = playlists
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        port.refreshPlaylists(caller, TestAccounts.A.id).orFail()

        assertEquals(playlists, port.playlists(reader, TestAccounts.A.id).orFail())
        assertTrue(port.refreshPlaylists(reader, TestAccounts.A.id) is UseCaseResult.Failure)
    }

    /** E12, DEC H1, H8: the context holds the end actions and the process watcher of the system (their fakes come first). */
    @Test
    fun theContextHasTheEndActionsAndTheProcessWatcherOfTheSystem() {
        assertIs<SystemEndActions>(context.getBean("systemEndActions"))
        assertIs<ProcessHandleWatcher>(context.getBean("processHandleWatcher"))
    }

    /** E12b, DEC I2, I8: the stored end action settings, and command lines run with their output beside the app's log. */
    @Test
    fun endCommandsRunWithTheStoredSettingsAndTheLogsFolder() {
        val logFile = Path.of(assertNotNull(environment.getProperty("logging.file.name"))).toAbsolutePath()

        assertIs<JdbcEndActionSettingsRepository>(context.getBean("endActionSettingsRepository"))
        assertEquals(logFile.parent, assertIs<EndCommandRunner>(context.getBean("endCommandRunner")).logs)
    }

    /** F9b, DEC V1: the settings dialog's port stores the end action settings in the database. */
    @Test
    fun theSettingsPortStoresTheEndActionSettings() {
        val port = context.getBean(ink.stroh.stfuok.core.port.inbound.SettingsPort::class.java)
        val edit = port.settings(caller).orFail().let {
            ink.stroh.stfuok.core.port.inbound.EditSettings(
                it.pollingInterval, it.safetyRescanInterval, it.stabilityPeriod, it.ignoredFiles, it.madeForKidsDefault,
                ink.stroh.stfuok.core.domain.EndActionSettings("echo im-kontext", scriptPath = "/tmp/ende.sh"),
            )
        }

        port.saveSettings(caller, edit).orFail()

        val stored = context.getBean(ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository::class.java).load()
        assertEquals(ink.stroh.stfuok.core.domain.EndActionSettings("echo im-kontext", scriptPath = "/tmp/ende.sh"), stored)
        port.saveSettings(caller, edit.copy(endActions = ink.stroh.stfuok.core.domain.EndActionSettings())).orFail()
    }

    /** E13a, DEC Q126, Q129, J4, J5: the real Updater adapters; downloads go to "updates" beside the database. */
    @Test
    fun theContextHasTheUpdaterAdapters() {
        val database = Path.of(assertNotNull(context.getBean(DatabaseSettings::class.java)).sqliteFile.toString()).toAbsolutePath()

        assertIs<GitHubReleaseSource>(context.getBean("gitHubReleaseSource"))
        assertIs<Ed25519UpdateVerifier>(context.getBean("ed25519UpdateVerifier"))
        assertIs<HelperUpdateInstaller>(context.getBean("helperUpdateInstaller"))
        assertIs<ResourceReleaseNotes>(context.getBean("resourceReleaseNotes"))
        assertEquals(database.parent.resolve("updates"), assertIs<HttpUpdateDownloader>(context.getBean("httpUpdateDownloader")).folder)
    }

    /** E9, DEC Q113: the context holds the file system on java.nio (its in-memory fake comes first). */
    @Test
    fun theContextHasTheRealFileSystem() {
        assertIs<NioFileSystem>(context.getBean("nioFileSystem"))
    }

    /** E10, DEC F4, F7: the context holds the native directory monitoring of this OS (its fake comes first). */
    @Test
    fun theContextHasTheNativeDirectoryMonitoring() {
        val source = assertIs<NativeDirectoryChangeSource>(context.getBean("nativeDirectoryChangeSource"))

        assertEquals("inotify", source.mechanism)
    }

    /** E11, DEC G1, G5: the context holds the taskbar progress of the system, off in this headless JVM (its fake comes first). */
    @Test
    fun theContextHasTheTaskbarProgressOfTheSystem() {
        val taskbar = assertIs<SystemTaskbarProgress>(context.getBean("systemTaskbarProgress"))

        assertEquals(TaskbarChoice.None("headless JVM"), taskbar.choice)
    }

    /** E8, DEC E1: the context holds the desktop notifications of the system, off in this headless JVM (its fake comes first). */
    @Test
    fun theContextHasTheDesktopNotificationsOfTheSystem() {
        val desktop = assertIs<SystemDesktopNotifications>(context.getBean("systemDesktopNotifications"))

        assertEquals(DesktopChoice.None("headless JVM"), desktop.choice)
    }

    /** DEC Q112: the app logs into the folder "logs" beside its database (here below target/it-db). */
    @Test
    fun theAppLogsIntoTheFolderLogsBesideTheDatabase() {
        val file = Path.of(assertNotNull(environment.getProperty("logging.file.name"), "no log file configured"))

        assertTrue(file.startsWith(Path.of("target", "it-db").toAbsolutePath()) && file.endsWith(Path.of("logs", "stfu-ok.log")), "unexpected log file $file")
        assertTrue(Files.size(file) > 0, "nothing logged to $file")
    }

    /** DEC Q106: refreshed through the port, cached in the database, read in the UI language. */
    @Test
    fun categoriesAndLanguagesCanBeRefreshedAndReadInTheContext() {
        val port = assertNotNull(categoryLanguagePorts.ifAvailable, "no CategoryLanguagePort in the application context")
        val source = categoryLanguageSources.getObject() as FakeCategoryLanguageSource
        source.categories[TestAccounts.A.id] = listOf(VideoCategory("20", "Gaming"))
        source.languages[TestAccounts.A.id] = listOf(VideoLanguage("de", "de", "Deutsch"))
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        port.refreshCategories(caller, TestAccounts.A.id).orFail()
        port.refreshLanguages(caller, TestAccounts.A.id).orFail()

        assertEquals(listOf(VideoCategory("20", "Gaming")), port.categories(reader, TestAccounts.A.id).orFail())
        assertEquals(listOf(VideoLanguage("de", "de", "Deutsch")), port.languages(reader, TestAccounts.A.id).orFail())
        assertTrue(port.refreshCategories(reader, TestAccounts.A.id) is UseCaseResult.Failure)
    }

    @Test
    fun theBandwidthLimitCanBeUsedInTheContext() {
        val port = assertNotNull(bandwidthLimits.ifAvailable, "no BandwidthLimitPort in the application context")
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        val set = port.setBandwidthLimit(caller, BandwidthLimit(enabled = false, bytesPerSecond = 400_000)).orFail()

        assertEquals(set, port.bandwidthLimit(reader).orFail())
        assertTrue(port.setBandwidthLimit(reader, set) is UseCaseResult.Failure)
    }

    @Test
    fun headlessTestClientDrivesTheUseCasesWithoutUi() {
        val client = HeadlessTestClient(watchPaths.getObject(), eventPort, caller)

        // Template 2 is account B's own (seeded); template 1 belongs to A and is refused (DEC Q156).
        client.addWatchDirectory(TestAccounts.B.id.value, "/videos/first", 2)
        client.addWatchDirectory(TestAccounts.B.id.value, "/videos/second", 2)

        assertEquals(listOf("/videos/first", "/videos/second"), client.watchDirectories(TestAccounts.B.id.value))

        // DEC Q155, Q157: the client also orders and removes directories through the port.
        client.moveWatchDirectoryUp(TestAccounts.B.id.value, "/videos/second")
        assertEquals(listOf("/videos/second", "/videos/first"), client.watchDirectories(TestAccounts.B.id.value))
        client.removeWatchDirectory(TestAccounts.B.id.value, "/videos/second")
        assertEquals(listOf("/videos/first"), client.watchDirectories(TestAccounts.B.id.value))
    }

    @Test
    fun theContextEnforcesThePermissionsOfTheUseCases() {
        val readOnly = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        val result = watchPaths.getObject().add(readOnly, AddWatchPath(TestAccounts.A.id, "/videos/denied", TemplateId(1)))

        assertEquals(ResultCategory.PERMISSION_DENIED, result.category)
    }

    @Test
    fun headlessTestClientFollowsTheEventsOfItsActions() {
        val client = HeadlessTestClient(watchPaths.getObject(), eventPort, caller)

        client.addWatchDirectory("account-followed", "/videos/followed", 3)

        assertEquals(
            listOf("WATCH_PATH_ADDED /videos/followed"),
            client.receivedEvents.map { "${it.type} ${it.data["directory"]}" },
        )
    }


    /** DEC Q31h: the adapters hand their results to the core on one thread, one task after the other. */
    @Test
    fun theCoreExecutorRunsTasksOneAfterTheOtherOnOneThread() {
        val executor = context.getBean("coreExecutor", ExecutorService::class.java)

        val threads = (1..3).map { executor.submit<String> { Thread.currentThread().name } }.map { it.get(10, TimeUnit.SECONDS) }

        assertEquals(listOf("stfu-ok-core", "stfu-ok-core", "stfu-ok-core"), threads)
    }
}
