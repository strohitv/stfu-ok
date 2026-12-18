package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountData
import ink.stroh.stfuok.core.domain.DataExport
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.SettingsData
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.ExportAll
import ink.stroh.stfuok.core.port.inbound.ExportPort
import ink.stroh.stfuok.core.port.inbound.ExportSummary
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.domain.UiSettings
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.core.port.outbound.ExportWriter
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import java.io.IOException
import java.time.Clock

/**
 * The JSON export of all user data (spec/11 "data safety", DEC Q79, Q80): every account with its templates, watch
 * paths, queue and archive entries, and the stored settings, handed to the [writer] in one piece.
 */
class ExportService(
    private val accounts: AccountRepository,
    private val templates: TemplateRepository,
    private val watchPaths: WatchPathRepository,
    private val queue: QueueRepository,
    private val archive: ArchiveRepository,
    private val autoUploaderSettings: AutoUploaderSettingsRepository,
    private val updaterSettings: UpdaterSettingsRepository,
    private val playlistServiceSettings: PlaylistServiceSettingsRepository,
    private val endActionSettings: EndActionSettingsRepository,
    private val templateSettings: TemplateSettingsRepository,
    private val writer: ExportWriter,
    private val clock: Clock,
    private val appVersion: String,
    private val log: System.Logger = System.getLogger(ExportService::class.java.name),
    private val ui: UiSettingsRepository? = null,
) : ExportPort {
    override fun exportAll(caller: CallerContext, command: ExportAll): UseCaseResult<ExportSummary> {
        val export = DataExport(
            DataExport.FORMAT_VERSION,
            clock.instant(),
            appVersion,
            accounts.list().map(::accountData),
            SettingsData(
                autoUploaderSettings.load(), updaterSettings.load(), playlistServiceSettings.load(), endActionSettings.load(),
                templateSettings.load(), ui?.load() ?: UiSettings(),
            ),
        )
        try {
            writer.write(command.target, export)
        } catch (failure: IOException) {
            log.log(System.Logger.Level.WARNING, "The export to ${command.target} failed", failure)
            return UseCaseResult.Failure(UseCaseError(ErrorCode.EXPORT_FAILED, listOf(command.target)))
        }
        return UseCaseResult.Success(
            ExportSummary(
                accounts = export.accounts.size,
                templates = export.accounts.sumOf { it.templates.size },
                watchPaths = export.accounts.sumOf { it.watchPaths.size },
                queueEntries = export.accounts.sumOf { it.queueEntries.size },
                archiveEntries = export.accounts.sumOf { it.archiveEntries.size },
            ),
        )
    }

    /** The export holds everything at once, so one page holds all entries of the account; never resume data (Q80). */
    private fun accountData(account: Account) = AccountData(
        account,
        templates.findByAccount(account.id),
        watchPaths.findByAccount(account.id),
        queue.query(QueueFilter(accountId = account.id), ALL).items.map { it.copy(resumeData = null) },
        archive.query(account.id, ALL).items,
    )

    private companion object {
        val ALL = PageRequest(0, Int.MAX_VALUE)
    }
}
