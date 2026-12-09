package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The template model of the old app (analysis/06 1.1), data only. */
class TemplateTest {

    @Test
    fun privacyAndLicenseValuesAreStable() {
        assertEquals(listOf("PRIVATE", "UNLISTED", "PUBLIC"), Privacy.entries.map { it.name })
        assertEquals(listOf("YOUTUBE", "CREATIVE_COMMONS"), License.entries.map { it.name })
    }

    /** Defaults of the old empty template (analysis/05 2.2, analysis/06 1.1); scripts start empty (DEC Q28b). */
    @Test
    fun theEmptyTemplateHasTheDefaultsOfTheOldApp() {
        val empty = Template.empty(TestAccounts.A.id)

        assertEquals(Template.EMPTY_ID, empty.id)
        assertEquals(TestAccounts.A.id, empty.accountId)
        assertEquals(listOf("", "", "", "", ""), listOf(empty.name, empty.title, empty.description, empty.tags, empty.thumbnailPath))
        assertEquals(listOf<Any>(20, "de", Privacy.PRIVATE, License.YOUTUBE), listOf(empty.categoryId, empty.defaultLanguage, empty.privacy, empty.license))
        assertEquals(
            listOf(true, false, true, false, false),
            listOf(empty.embeddable, empty.publicStatsViewable, empty.notifySubscribers, empty.autoLevels, empty.stabilize),
        )
        assertEquals(false, empty.shouldPublishAt)
        assertEquals(emptyList(), empty.publishTimes)
        assertNull(empty.nextUploadSuggestion)
        assertEquals(listOf(false, false), listOf(empty.addToPlaylist, empty.sendToPlaylistService))
        assertNull(empty.playlistId)
        assertNull(empty.playlistServiceAccountId)
        assertEquals(emptyList(), empty.plannedVideos)
        assertEquals(false, empty.expertMode)
        assertEquals(listOf("", "", ""), listOf(empty.preparationScript, empty.cleanupScript, empty.extraJars))
    }

    /** analysis/07 1.1: by default the desktop tells about finished and failed uploads; no mail. */
    @Test
    fun aNewTemplateNotifiesOnTheDesktopAboutFinishedAndFailedUploads() {
        assertEquals(
            NotificationSettings(desktop = setOf(NotificationEvent.UPLOAD_FINISHED, NotificationEvent.UPLOAD_FAILED), mail = emptySet(), mailReceiver = ""),
            Template(TemplateId(1), TestAccounts.A.id).notifications,
        )
    }
}
