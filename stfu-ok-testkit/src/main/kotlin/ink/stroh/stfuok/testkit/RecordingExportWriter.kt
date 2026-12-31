package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.DataExport
import ink.stroh.stfuok.core.port.outbound.ExportWriter
import java.io.IOException

/** Fake [ExportWriter]: keeps what was written where; [failure] makes the next write fail. */
class RecordingExportWriter : ExportWriter {
    val written = mutableListOf<Pair<String, DataExport>>()
    var failure: IOException? = null

    override fun write(target: String, export: DataExport) {
        failure?.let { throw it }
        written += target to export
    }
}
