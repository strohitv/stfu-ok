package ink.stroh.stfuok.core.port.inbound

/** Inbound port for the JSON export of all user data (spec/11 "data safety", DEC Q79, Q80). */
interface ExportPort {
    /** Writes every account's data and the settings to [ExportAll.target]; the menu entry and file dialog come in F. */
    @RequiresPermission(Permission.EXPORT_DATA)
    fun exportAll(caller: CallerContext, command: ExportAll): UseCaseResult<ExportSummary>
}

/** [target] is the path of the file to write; an existing file is replaced. */
data class ExportAll(val target: String)

/** How much the export holds. */
data class ExportSummary(val accounts: Int, val templates: Int, val watchPaths: Int, val queueEntries: Int, val archiveEntries: Int)
