package ink.stroh.stfuok.testkit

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
        )

        assertEquals(
            mapOf("thumbnail" to setOf(UploadStep.THUMBNAIL), "playlist" to setOf(UploadStep.PLAYLIST)) +
                (changes.keys - setOf("thumbnail", "playlist")).associateWith { setOf(UploadStep.DETAILS) },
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
}
