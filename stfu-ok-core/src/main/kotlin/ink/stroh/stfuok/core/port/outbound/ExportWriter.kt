package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.DataExport
import java.io.IOException

/** Outbound port: writes the export as a file at [target] (DEC Q79, Q81); all or nothing. */
interface ExportWriter {
    @Throws(IOException::class)
    fun write(target: String, export: DataExport)
}
