package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import kotlin.test.Test
import kotlin.test.assertEquals

class PlannedVideoTest {

    /** analysis/06 1.4: name with or without extension, case-insensitive, the first match wins. */
    @Test
    fun theFirstEntryNamedLikeTheFileIsThePlannedVideo() {
        val template = Template(TemplateId(1), TestAccounts.A.id).copy(
            plannedVideos = listOf(
                PlannedVideo("other", mapOf("x" to "0")),
                PlannedVideo("FOLGE 12.MP4", mapOf("x" to "1")),
                PlannedVideo("folge 12", mapOf("x" to "2")),
            ),
        )

        val found = listOf("Folge 12" to "Folge 12.mp4", "Folge 13" to "Folge 13.mp4")
            .map { (name, withExtension) -> template.plannedVideoFor(name, withExtension)?.fields?.get("x") }

        assertEquals(listOf("1", null), found)
    }

    /** analysis/06 1.4: field names compare trimmed and lowercased; a missing field is empty. */
    @Test
    fun aFieldIsFoundByItsTrimmedLowercaseName() {
        val planned = PlannedVideo("Folge 12", mapOf(" Episode " to "12"))

        assertEquals(listOf("12", ""), listOf(planned.field("episode"), planned.field("season")))
    }
}
