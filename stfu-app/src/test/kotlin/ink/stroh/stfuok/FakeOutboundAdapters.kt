package ink.stroh.stfuok

import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes
import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.TransactionPort
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import ink.stroh.stfuok.testkit.FakeDesktopNotificationPort
import ink.stroh.stfuok.testkit.FakeDirectoryChangeSource
import ink.stroh.stfuok.testkit.FakeEndActionPort
import ink.stroh.stfuok.testkit.FakeMailNotificationPort
import ink.stroh.stfuok.testkit.FakePlaylistSource
import ink.stroh.stfuok.testkit.FakeProcessWatcher
import ink.stroh.stfuok.testkit.FakeReleaseSource
import ink.stroh.stfuok.testkit.FakeScriptPort
import ink.stroh.stfuok.testkit.FakeTaskbarProgress
import ink.stroh.stfuok.testkit.FakeTransactions
import ink.stroh.stfuok.testkit.FakeUpdateAdapters
import ink.stroh.stfuok.testkit.FakeUploadPort
import ink.stroh.stfuok.testkit.InMemoryArchiveRepository
import ink.stroh.stfuok.testkit.InMemoryFileSystem
import ink.stroh.stfuok.testkit.InMemoryPlaylistRepository
import ink.stroh.stfuok.testkit.InMemoryQueueRepository
import ink.stroh.stfuok.testkit.InMemoryTemplateRepository
import ink.stroh.stfuok.testkit.InMemoryUpdaterSettingsRepository
import ink.stroh.stfuok.testkit.InMemoryWatchPathRepository
import ink.stroh.stfuok.testkit.ManualScheduler
import ink.stroh.stfuok.testkit.MutableClock
import ink.stroh.stfuok.testkit.TestAccounts
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean

/** The in-memory fakes of the testkit as outbound adapters of a test application context. */
@TestConfiguration(proxyBeanMethods = false)
class FakeOutboundAdapters {

    @Bean
    fun watchPathRepository(): WatchPathRepository = InMemoryWatchPathRepository()

    @Bean
    fun queueRepository(): QueueRepository = InMemoryQueueRepository()

    @Bean
    fun archiveRepository(): ArchiveRepository = InMemoryArchiveRepository()

    @Bean
    fun fileSystem(): FileSystemPort = InMemoryFileSystem()

    /** The fake file system uses "/" and case-sensitive names. */
    @Bean
    fun pathRules(): PathRules = PathRules.LINUX

    /** Runs nothing unless a test advances it; the production clock stays untouched. */
    @Bean
    fun scheduler(): SchedulerPort = ManualScheduler(MutableClock())

    @Bean
    fun directoryChangeSource(): DirectoryChangeSource = FakeDirectoryChangeSource()

    @Bean
    fun uploadPort(): UploadPort = FakeUploadPort()

    @Bean
    fun scriptPort(): ScriptPort = FakeScriptPort()

    @Bean
    fun endActionPort(): EndActionPort = FakeEndActionPort()

    @Bean
    fun processWatcherPort(): ProcessWatcherPort = FakeProcessWatcher()

    @Bean
    fun desktopNotificationPort(): DesktopNotificationPort = FakeDesktopNotificationPort()

    @Bean
    fun mailNotificationPort(): MailNotificationPort = FakeMailNotificationPort()

    @Bean
    fun playlistSourcePort(): PlaylistSourcePort = FakePlaylistSource()

    /** Playlists are cached in memory until the database adapters come (DEC Q50). */
    @Bean
    fun playlistRepository(): PlaylistRepository = InMemoryPlaylistRepository()

    /** The headless modes get a no-op adapter later (spec/08); tests record the calls. */
    @Bean
    fun taskbarProgressPort(): TaskbarProgressPort = FakeTaskbarProgress()

    /** The Updater's adapters (GitHub Releases, per-OS installer) come with the packaging; tests use fakes. */
    @Bean
    fun releaseSource(): ReleaseSource = FakeReleaseSource()

    /** Downloader, verifier and installer in one fake. */
    @Bean
    fun updateAdapters(): FakeUpdateAdapters = FakeUpdateAdapters()

    @Bean
    fun installedReleaseNotes(): InstalledReleaseNotes = InstalledReleaseNotes { "<h1>Neu</h1>" }

    @Bean
    fun updaterSettingsRepository(): UpdaterSettingsRepository = InMemoryUpdaterSettingsRepository()

    @Bean
    fun transactionPort(): TransactionPort = FakeTransactions()

    @Bean
    fun templateRepository(): TemplateRepository = InMemoryTemplateRepository(TEMPLATE_OF_A)

    companion object {
        /** The one template the fake template repository holds. */
        val TEMPLATE_OF_A = Template(TemplateId(1), TestAccounts.A.id)
    }
}
