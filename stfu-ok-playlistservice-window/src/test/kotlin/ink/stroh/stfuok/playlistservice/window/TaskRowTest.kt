package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.TaskErrorJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7a item 19, P7: one line of the table "Aufgaben". */
class TaskRowTest {
    private val texts = WindowTexts(Locale.GERMAN)
    private val zone = ZoneId.of("Europe/Berlin")
    private val task = TaskJson(
        id = 7, channel = 3, videoId = "dQw4w9WgXcQ", playlistId = "PL-1", dueAt = Instant.parse("2026-12-24T17:30:00Z"), state = "OPEN",
        attempts = 0, version = 1, changedAt = Instant.parse("2026-12-24T09:00:00Z"), videoTitle = null, playlistTitle = null, lastError = null,
        notPublicSince = null, temporaryFailures = 0, failingSince = null,
    )

    @Test
    fun aRowShowsTitlesOrIdsTheLocalTimeStateAttemptsAndTheLastError() {
        val plain = TaskRow.of(task, texts, zone)
        assertEquals(listOf("dQw4w9WgXcQ", "PL-1", "24.12.2026 18:30", "Offen", "0", ""), plain.cells())

        val failed = TaskRow.of(
            task.copy(videoTitle = "Folge 1", playlistTitle = "Musik", state = "FAILED", attempts = 3, lastError = TaskErrorJson("VIDEO_NOT_FOUND", "gone")),
            texts,
            zone,
        )
        assertEquals(listOf("Folge 1", "Musik", "24.12.2026 18:30", "Fehlgeschlagen", "3", "Das Video gibt es nicht (mehr). (gone)"), failed.cells())
        assertEquals("Erledigt", TaskRow.of(task.copy(state = "DONE"), texts, zone).state)
    }
}
