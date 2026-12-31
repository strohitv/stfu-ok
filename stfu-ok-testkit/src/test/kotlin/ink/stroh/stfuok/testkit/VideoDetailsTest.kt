package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class VideoDetailsTest {

    private val before = VideoDetails()

    /** analysis/04 1.7, DEC Q33i: tags re-run the details step too; the old app ignored them. */
    @Test
    fun eachChangedFieldReRunsItsStep() {
        val changes = mapOf(
            "thumbnail" to before.copy(thumbnail = "/videos/a.jpg"),
            "title" to before.copy(title = "New"),
            "description" to before.copy(description = "New"),
            "tags" to before.copy(tags = listOf("new")),
            "category" to before.copy(category = "20"),
            "language" to before.copy(language = "de"),
            "license" to before.copy(license = License.CREATIVE_COMMONS),
            "privacy" to before.copy(privacy = Privacy.PUBLIC),
            "publishAt" to before.copy(publishAt = Instant.EPOCH),
            "embeddable" to before.copy(embeddable = false),
            "publicStats" to before.copy(publicStats = false),
            "playlist" to before.copy(playlistId = "PL1"),
            "route" to before.copy(playlistViaService = true),
        )

        // PS8 P6: playlist, route and publication time also re-run the playlist service's step.
        val service = setOf(UploadStep.PLAYLIST, UploadStep.PLAYLIST_SERVICE)
        assertEquals(
            mapOf(
                "thumbnail" to setOf(UploadStep.THUMBNAIL), "playlist" to service, "route" to service,
                "publishAt" to setOf(UploadStep.DETAILS, UploadStep.PLAYLIST_SERVICE),
            ) + (changes.keys - setOf("thumbnail", "playlist", "route", "publishAt")).associateWith { setOf(UploadStep.DETAILS) },
            changes.mapValues { (_, changed) -> before.stepsAffectedBy(changed) },
        )
        assertEquals(emptySet(), before.stepsAffectedBy(before))
    }

    /** analysis/03 3.4, DEC B3: insert options cannot change after the upload; "made for kids" is a detail. */
    @Test
    fun insertOptionsRerunNoStepAndMadeForKidsRerunsTheDetails() {
        val details = VideoDetails(title = "A")

        assertEquals(emptySet(), details.stepsAffectedBy(details.copy(notifySubscribers = false, autoLevels = true, stabilize = true)))
        assertEquals(setOf(UploadStep.DETAILS), details.stepsAffectedBy(details.copy(madeForKids = true)))
    }

    /** SC17: the details step sends only the fields that changed, so each one it sends has a name. */
    @Test
    fun eachFieldOfTheDetailsStepIsNamedWhenItChanges() {
        val changes = mapOf(
            DetailField.TITLE to before.copy(title = "New"),
            DetailField.DESCRIPTION to before.copy(description = "New"),
            DetailField.TAGS to before.copy(tags = listOf("new")),
            DetailField.CATEGORY to before.copy(category = "20"),
            DetailField.LANGUAGE to before.copy(language = "de"),
            DetailField.LICENSE to before.copy(license = License.CREATIVE_COMMONS),
            DetailField.PRIVACY to before.copy(privacy = Privacy.PUBLIC),
            DetailField.PUBLISH_AT to before.copy(publishAt = Instant.EPOCH),
            DetailField.EMBEDDABLE to before.copy(embeddable = false),
            DetailField.PUBLIC_STATS to before.copy(publicStats = false),
            DetailField.MADE_FOR_KIDS to before.copy(madeForKids = true),
        )

        assertEquals(DetailField.entries.toSet(), changes.keys)
        assertEquals(changes.keys.associateWith { setOf(it) }, changes.mapValues { (_, changed) -> before.changedFields(changed) })
        val notSentByTheDetailsStep = before.copy(thumbnail = "/a.jpg", playlistId = "PL1", notifySubscribers = false, autoLevels = true, stabilize = true)
        assertEquals(emptySet(), before.changedFields(notSentByTheDetailsStep))
    }
}
