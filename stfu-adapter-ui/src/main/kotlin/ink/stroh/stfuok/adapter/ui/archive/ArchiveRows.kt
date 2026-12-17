package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Turns archive entries into the lines of the archive tab (old W1, DEC Q199, Q202). */
class ArchiveRows(zone: ZoneId) {
    private val archived = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(zone)

    /** "Video" is the title, or the file name when there is none (hand-added files). */
    fun row(entry: ArchiveEntryView) = ArchiveRow(
        entry.id,
        entry.title ?: entry.videoFile.substringAfterLast('/').substringAfterLast('\\'),
        entry.videoFile,
        archived.format(entry.archivedAt),
    )
}

/** One line of the archive tab: Video, Pfad, Archiviert am. */
data class ArchiveRow(val id: ArchiveEntryId, val video: String, val path: String, val archived: String)
