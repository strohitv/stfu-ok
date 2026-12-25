package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ExportService
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.domain.AccountData
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.DataExport
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.SettingsData
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.ExportAll
import ink.stroh.stfuok.core.port.inbound.ExportPort
import ink.stroh.stfuok.core.port.inbound.ExportSummary
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.io.IOException
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "data safety", DEC Q79, Q80: the JSON export of all user data. */
class ExportServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val clock = MutableClock()
    private val accounts = InMemoryAccountRepository()
    private val templates = InMemoryTemplateRepository(
        Template(TemplateId(1), TestAccounts.A.id, name = "Let's Play"),
        Template(TemplateId(2), TestAccounts.B.id, name = "Vlog"),
    )
    private val watchPaths = InMemoryWatchPathRepository()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val autoUploaderSettings = InMemoryAutoUploaderSettingsRepository()
    private val updaterSettings = InMemoryUpdaterSettingsRepository()
    private val playlistServiceSettings = InMemoryPlaylistServiceSettingsRepository()
    private val endActionSettings = InMemoryEndActionSettingsRepository()
    private val templateSettings = InMemoryTemplateSettingsRepository()
    private val uiSettings = InMemoryUiSettingsRepository()
    private val writer = RecordingExportWriter()
    private val service = ExportService(
        accounts, templates, watchPaths, queue, archive, autoUploaderSettings, updaterSettings, playlistServiceSettings,
        endActionSettings, templateSettings, writer, clock, "1.2.3", ui = uiSettings,
    )

    private fun watchPath(template: Template, directory: String) = watchPaths.add(
        WatchPath(WatchPathId(0), template.accountId, directory, template.id, "*.mp4", false, false, false, SearchOrder.NAME_ASCENDING, false, null),
    )

    @Test
    fun everyAccountWithItsDataAndTheSettingsAreWrittenToTheTarget() {
        listOf(TestAccounts.A, TestAccounts.B).forEach(accounts::save)
        val (letsPlay, vlog) = listOf(TemplateId(1), TemplateId(2)).map { templates.find(it)!! }
        val pathA = watchPath(letsPlay, "/videos/lp")
        val pathB = watchPath(vlog, "/videos/vlog")
        val queuedA = queue.add(QueueEntry(TestAccounts.A.id, letsPlay.id, "/videos/lp/1.mp4"))
        val archivedB = archive.add(ArchiveEntry(TestAccounts.B.id, "/videos/vlog/0.mp4", vlog.id, Instant.parse("2026-01-01T10:00:00Z")))
        autoUploaderSettings.save(AutoUploaderSettings(stabilityPeriod = Duration.ofSeconds(8)))
        updaterSettings.save(UpdaterSettings(lastStartedVersion = "1.2.2"))
        playlistServiceSettings.save(PlaylistServiceSettings(address = "playlists.local"))
        endActionSettings.save(EndActionSettings(scriptPath = "/home/me/after.sh", closeAppWhenScriptStarts = true))
        templateSettings.save(TemplateSettings(madeForKidsDefault = true))
        uiSettings.save(ink.stroh.stfuok.core.domain.UiSettings("en"))

        val summary = service.exportAll(caller, ExportAll("/backup/stfu-ok.json")).orFail()

        assertEquals(ExportSummary(accounts = 2, templates = 2, watchPaths = 2, queueEntries = 1, archiveEntries = 1), summary)
        assertEquals(
            listOf(
                "/backup/stfu-ok.json" to DataExport(
                    DataExport.FORMAT_VERSION, clock.instant(), "1.2.3",
                    listOf(
                        AccountData(TestAccounts.A, listOf(letsPlay), listOf(pathA), listOf(queuedA), emptyList()),
                        AccountData(TestAccounts.B, listOf(vlog), listOf(pathB), emptyList(), listOf(archivedB)),
                    ),
                    SettingsData(
                        AutoUploaderSettings(stabilityPeriod = Duration.ofSeconds(8)),
                        UpdaterSettings(lastStartedVersion = "1.2.2"),
                        PlaylistServiceSettings(address = "playlists.local"),
                        EndActionSettings(scriptPath = "/home/me/after.sh", closeAppWhenScriptStarts = true),
                        TemplateSettings(madeForKidsDefault = true),
                        ink.stroh.stfuok.core.domain.UiSettings("en"),
                    ),
                ),
            ),
            writer.written,
        )
    }

    /** spec/11, DEC Q80: no resume data at all leaves the database, not even for an interrupted upload. */
    @Test
    fun queueEntriesAreExportedWithoutResumeData() {
        accounts.save(TestAccounts.A)
        val resume = ResumeData("session-1", 256, 1024, Instant.parse("2026-01-01T09:00:00Z"), Instant.parse("2026-01-01T10:00:00Z"))
        val interrupted = queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/lp/1.mp4", JobState.INTERRUPTED, resumeData = resume))

        service.exportAll(caller, ExportAll("/backup/stfu-ok.json")).orFail()

        assertEquals(listOf(interrupted.copy(resumeData = null)), writer.written.single().second.accounts.single().queueEntries)
    }

    /** DEC Q79: a file that cannot be written is a stable error naming the target; the cause goes to the log only. */
    @Test
    fun aFailedWriteIsAnErrorNamingTheTarget() {
        writer.failure = IOException("disk full")

        val result = service.exportAll(caller, ExportAll("/backup/stfu-ok.json"))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.EXPORT_FAILED, listOf("/backup/stfu-ok.json"))), result)
    }

    /** DEC Q79: exporting needs EXPORT_DATA; a caller without it writes nothing. */
    @Test
    fun aCallerWithoutTheExportPermissionIsDenied() {
        val protected = PermissionEnforcement.protect(ExportPort::class.java, service)
        val webClient = CallerContext(CallerKind.WEB_CLIENT, Permission.entries.toSet() - Permission.EXPORT_DATA)

        val result = protected.exportAll(webClient, ExportAll("/backup/stfu-ok.json"))

        assertEquals(ErrorCode.PERMISSION_DENIED to emptyList<Pair<String, DataExport>>(), (result as UseCaseResult.Failure).error.code to writer.written)
    }
}
