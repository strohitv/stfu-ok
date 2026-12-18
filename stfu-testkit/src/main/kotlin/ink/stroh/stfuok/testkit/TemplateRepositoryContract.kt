package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Contract every [TemplateRepository] implementation must fulfil (the fake and the real adapters). */
abstract class TemplateRepositoryContract {

    /** A repository that holds exactly [templates]. */
    protected abstract fun createRepository(vararg templates: Template): TemplateRepository

    /** DEC Q175, F14: "Endgültig löschen" removes the template for good; the others stay. */
    @Test
    fun aDeletedTemplateIsGone() {
        val repository = createRepository(Template(TemplateId(1), TestAccounts.A.id, name = "eins"), Template(TemplateId(2), TestAccounts.A.id, name = "zwei"))

        repository.delete(TemplateId(1))

        kotlin.test.assertNull(repository.find(TemplateId(1)))
        assertEquals(listOf("zwei"), repository.findByAccount(TestAccounts.A.id).map { it.name })
    }

    @Test
    fun aTemplateIsFoundByItsIdAndAnUnknownIdFindsNothing() {
        val a = Template(TemplateId(1), TestAccounts.A.id)
        val b = Template(TemplateId(2), TestAccounts.B.id)
        val repository = createRepository(a, b)

        assertEquals(b, repository.find(TemplateId(2)))
        assertNull(repository.find(TemplateId(3)))
    }

    /** spec/06 rule 5: only the templates of the given account, in id order. */
    @Test
    fun theTemplatesOfOneAccountAreFoundInIdOrder() {
        val a1 = Template(TemplateId(1), TestAccounts.A.id, name = "eins")
        val b = Template(TemplateId(2), TestAccounts.B.id)
        val a3 = Template(TemplateId(3), TestAccounts.A.id, name = "drei")
        val repository = createRepository(a1, b, a3)

        assertEquals(listOf(a1, a3), repository.findByAccount(TestAccounts.A.id))
    }

    /** DEC Q42d: only the suggestion changes; the other template is untouched. */
    @Test
    fun theNextUploadSuggestionIsSaved() {
        val a = Template(TemplateId(1), TestAccounts.A.id)
        val b = Template(TemplateId(2), TestAccounts.B.id)
        val repository = createRepository(a, b)

        repository.saveNextUploadSuggestion(TemplateId(1), LocalDateTime.parse("2026-12-14T18:00"))

        assertEquals(a.copy(nextUploadSuggestion = LocalDateTime.parse("2026-12-14T18:00")), repository.find(TemplateId(1)))
        assertEquals(b, repository.find(TemplateId(2)))
    }

    /** Every value of a template survives storing it, the order of publish times and planned videos included. */
    @Test
    fun anAddedTemplateGetsItsOwnIdAndKeepsAllItsValues() {
        val repository = createRepository()
        val full = Template(
            TemplateId(0), TestAccounts.A.id, name = "Let's Play", title = "<<<title>>> #<<<number>>>",
            description = "Teil <<<number>>>", tags = "lp, spiel", thumbnailPath = "/thumbs/<<<number>>>.png", categoryId = 22,
            defaultLanguage = "en", privacy = Privacy.UNLISTED, license = License.CREATIVE_COMMONS, embeddable = false,
            publicStatsViewable = true, notifySubscribers = false, autoLevels = true, stabilize = true, madeForKids = true, shouldPublishAt = true,
            publishTimes = listOf(PublishTime(DayOfWeek.WEDNESDAY, LocalTime.of(18, 0), 0), PublishTime(DayOfWeek.MONDAY, LocalTime.of(17, 30), 1)),
            nextUploadSuggestion = LocalDateTime.parse("2026-12-14T18:00"), addToPlaylist = true, playlistId = "PL1",
            sendToPlaylistService = true, playlistServiceAccountId = 7, playlistServicePlaylistId = "PL2",
            playlistServicePlaylistTitle = "Dienst", plannedVideos = listOf(
                PlannedVideo("Teil 2", linkedMapOf("Titel" to "Boss", "Ort" to "Höhle")),
                PlannedVideo("Teil 1", emptyMap()),
            ),
            expertMode = true, preparationScript = "prepare()", cleanupScript = "cleanup()", extraJars = "/jars/a.jar",
            notifications = NotificationSettings(
                desktop = setOf(NotificationEvent.VIDEO_FOUND),
                mail = setOf(NotificationEvent.UPLOAD_FAILED, NotificationEvent.UPLOAD_FINISHED),
                mailReceiver = "me@example.org",
            ),
        )

        val added = repository.add(full)
        val other = repository.add(Template(TemplateId(0), TestAccounts.B.id))

        assertNotEquals(added.id, other.id)
        assertEquals(full.copy(id = added.id), repository.find(added.id))
        assertEquals(Template(other.id, TestAccounts.B.id), repository.find(other.id))
    }

    /** DEC Q167: the order is stored; swapping changes it, a new template still goes to the end. */
    @Test
    fun swappingOrdersChangesTheListAndANewTemplateGoesToTheEnd() {
        val repository = createRepository()
        val first = repository.add(Template(TemplateId(0), TestAccounts.A.id, name = "eins"))
        val second = repository.add(Template(TemplateId(0), TestAccounts.A.id, name = "zwei"))

        repository.swapOrder(first.id, second.id)
        val third = repository.add(Template(TemplateId(0), TestAccounts.A.id, name = "drei"))

        assertEquals(listOf("zwei", "eins", "drei"), repository.findByAccount(TestAccounts.A.id).map { it.name })
        assertEquals(third, repository.find(third.id))
    }

    /** DEC Q167: update stores every value of the template, its lists replaced; the order and the other templates stay. */
    @Test
    fun updateStoresEveryValueAndReplacesTheLists() {
        val repository = createRepository()
        val stored = repository.add(
            Template(
                TemplateId(0), TestAccounts.A.id, name = "alt", publishTimes = listOf(PublishTime(DayOfWeek.MONDAY, LocalTime.NOON, 0)),
                plannedVideos = listOf(PlannedVideo("alt", mapOf("a" to "b"))),
                notifications = NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND), mailReceiver = "alt@example.org"),
            ),
        )
        val other = repository.add(Template(TemplateId(0), TestAccounts.A.id, name = "andere"))
        val changed = stored.copy(
            name = "neu", title = "<titel>", description = "d", tags = "t", thumbnailPath = "/t.png", categoryId = 22, defaultLanguage = "en",
            privacy = Privacy.PUBLIC, license = License.CREATIVE_COMMONS, embeddable = false, publicStatsViewable = true,
            notifySubscribers = false, autoLevels = true, stabilize = true, madeForKids = true, shouldPublishAt = true,
            publishTimes = listOf(PublishTime(DayOfWeek.FRIDAY, LocalTime.of(18, 0), 2)),
            nextUploadSuggestion = LocalDateTime.parse("2026-12-20T18:00"), addToPlaylist = true, playlistId = "PL9",
            plannedVideos = listOf(PlannedVideo("Teil 1", linkedMapOf("titel" to "Start")), PlannedVideo("Teil 2", emptyMap())),
            expertMode = true, preparationScript = "p()", cleanupScript = "c()", extraJars = "/x.jar",
            notifications = NotificationSettings(mail = setOf(NotificationEvent.UPLOAD_FAILED), mailReceiver = "neu@example.org"),
        )

        assertEquals(changed, repository.update(changed))
        assertEquals(listOf(changed, other), repository.findByAccount(TestAccounts.A.id))
        assertNull(repository.update(changed.copy(id = TemplateId(99))))
    }

    /** DEC Q168, Q179: the recycle bin mark is stored with its time (milliseconds) and cleared again; binned templates stay listed. */
    @Test
    fun theRecycleBinMarkIsStoredAndCleared() {
        val repository = createRepository()
        val binned = repository.add(Template(TemplateId(0), TestAccounts.A.id, name = "weg"))
        val kept = repository.add(Template(TemplateId(0), TestAccounts.A.id, name = "da"))
        val at = java.time.Instant.parse("2026-12-17T10:15:30.123Z")

        repository.saveRemovedAt(binned.id, at)
        val listed = repository.findByAccount(TestAccounts.A.id)
        repository.saveRemovedAt(kept.id, at)
        repository.saveRemovedAt(kept.id, null)

        assertEquals(listOf(binned.copy(removedAt = at), kept), listed)
        assertEquals(kept, repository.find(kept.id))
    }
}
