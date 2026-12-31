package ink.stroh.stfuok

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.EndActionPort
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes
import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.testkit.FakeDesktopNotificationPort
import ink.stroh.stfuok.testkit.FakeDirectoryChangeSource
import ink.stroh.stfuok.testkit.FakeEndActionPort
import ink.stroh.stfuok.testkit.FakeMailNotificationPort
import ink.stroh.stfuok.testkit.FakePlaylistSource
import ink.stroh.stfuok.testkit.FakeCategoryLanguageSource
import ink.stroh.stfuok.testkit.FakeProcessWatcher
import ink.stroh.stfuok.testkit.FakeReleaseSource
import ink.stroh.stfuok.testkit.FakeTaskbarProgress
import ink.stroh.stfuok.testkit.FakeUpdateAdapters
import ink.stroh.stfuok.testkit.FakeUploadPort
import ink.stroh.stfuok.testkit.InMemoryFileSystem
import ink.stroh.stfuok.testkit.ManualScheduler
import ink.stroh.stfuok.testkit.MutableClock
import ink.stroh.stfuok.testkit.TestAccounts
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary

/** The in-memory fakes of the testkit as outbound adapters of a test application context. */
@TestConfiguration(proxyBeanMethods = false)
class FakeOutboundAdapters {




    /** Wins over the file system on java.nio, which the context also holds (E9). */
    @Bean
    @Primary
    fun fileSystem(): FileSystemPort = InMemoryFileSystem()

    /** The fake file system uses "/" and case-sensitive names; wins over the rules of the running OS (F1b). */
    @Bean
    @Primary
    fun pathRules(): PathRules = PathRules.LINUX

    /** Runs nothing unless a test advances it; wins over the production scheduler (F1b). */
    @Bean
    @Primary
    fun scheduler(): SchedulerPort = ManualScheduler(MutableClock())

    /** Wins over the native directory monitoring, which the context also holds (E10). */
    @Bean
    @Primary
    fun directoryChangeSource(): DirectoryChangeSource = FakeDirectoryChangeSource()

    /** Wins over the YouTube adapter, which the context also holds (E4a). */
    @Bean
    @Primary
    fun uploadPort(): UploadPort = FakeUploadPort()

    /** Wins over the end actions of the system, which the context also holds (E12); nothing closes or shuts down. */
    @Bean
    @Primary
    fun endActionPort(): EndActionPort = FakeEndActionPort()

    /** Wins over the process watcher of the system, which the context also holds (E12). */
    @Bean
    @Primary
    fun processWatcherPort(): ProcessWatcherPort = FakeProcessWatcher()

    /** Wins over the desktop adapter of the system, which the context also holds (E8). */
    @Bean
    @Primary
    fun desktopNotificationPort(): DesktopNotificationPort = FakeDesktopNotificationPort()

    /** Wins over the Gmail adapter, which the context also holds (E7). */
    @Bean
    @Primary
    fun mailNotificationPort(): MailNotificationPort = FakeMailNotificationPort()

    /** Wins over the YouTube adapter, which the context also holds (E6a). */
    @Bean
    @Primary
    fun playlistSourcePort(): PlaylistSourcePort = FakePlaylistSource()

    /** Wins over the YouTube adapter, which the context also holds (E6c). */
    @Bean
    @Primary
    fun categoryLanguageSourcePort(): CategoryLanguageSourcePort = FakeCategoryLanguageSource()


    /** Wins over the taskbar progress of the system, which the context also holds (E11); tests record the calls. */
    @Bean
    @Primary
    fun taskbarProgressPort(): TaskbarProgressPort = FakeTaskbarProgress()

    /** Wins over the GitHub release source, which the context also holds (E13a); tests never reach GitHub. */
    @Bean
    @Primary
    fun releaseSource(): ReleaseSource = FakeReleaseSource()

    /** Downloader, verifier and installer in one fake; wins over the real ones (E13a), so nothing is installed. */
    @Bean
    @Primary
    fun updateAdapters(): FakeUpdateAdapters = FakeUpdateAdapters()

    @Bean
    @Primary
    fun installedReleaseNotes(): InstalledReleaseNotes = InstalledReleaseNotes { ReleaseNotes("<h1>Neu</h1>", null) }



    /** The repositories are the real SQLite ones on a fresh file (config/application.yaml); this seeds what the tests use. */
    @Bean
    fun seededData(accounts: AccountRepository, templates: TemplateRepository): SeededData {
        listOf(TestAccounts.A, TestAccounts.B, Account(FOLLOWED_ACCOUNT)).forEach(accounts::save)
        listOf(TEMPLATE_OF_A, Template(TemplateId(2), TestAccounts.B.id), Template(TemplateId(3), FOLLOWED_ACCOUNT))
            .filter { templates.find(it.id) == null } // already there when a test restarts on the same file
            .forEach { check(templates.add(it).id == it.id) { "template ${it.id} got another id" } }
        return SeededData
    }

    object SeededData

    companion object {
        /** The one template the fake template repository holds. */
        val TEMPLATE_OF_A = Template(TemplateId(1), TestAccounts.A.id)

        /** The account the event-following test of HeadlessStartupIT adds a directory for. */
        val FOLLOWED_ACCOUNT = AccountId("account-followed")
    }
}
