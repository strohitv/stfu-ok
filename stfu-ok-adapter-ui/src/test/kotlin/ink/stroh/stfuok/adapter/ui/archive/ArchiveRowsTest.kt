package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** The lines of the archive tab (old W1, DEC Q199, Q202): Video, Pfad, Archiviert am. */
class ArchiveRowsTest {
    private val rows = ArchiveRows(ZoneId.of("Europe/Berlin"))

    private fun entry(videoFile: String, title: String?) =
        ArchiveEntryView(ArchiveEntryId(7), AccountId("UC1"), videoFile, null, Instant.parse("2026-03-01T17:05:00Z"), title)

    /** The title when there is one, else the file name of either separator; the date in the system zone. */
    @Test
    fun aRowShowsTheTitleOrTheFileNameThePathAndTheLocalDate() {
        val shown = listOf(
            entry("/videos/lp/clip.mp4", "Let's Play #1"),
            entry("/videos/lp/clip.mp4", null),
            entry("C:\\Videos\\LP\\clip 2.mkv", null),
            entry("clip.mp4", null),
        ).map(rows::row)

        assertEquals(
            listOf(
                ArchiveRow(ArchiveEntryId(7), "Let's Play #1", "/videos/lp/clip.mp4", "01.03.2026 18:05"),
                ArchiveRow(ArchiveEntryId(7), "clip.mp4", "/videos/lp/clip.mp4", "01.03.2026 18:05"),
                ArchiveRow(ArchiveEntryId(7), "clip 2.mkv", "C:\\Videos\\LP\\clip 2.mkv", "01.03.2026 18:05"),
                ArchiveRow(ArchiveEntryId(7), "clip.mp4", "clip.mp4", "01.03.2026 18:05"),
            ),
            shown,
        )
    }
}
