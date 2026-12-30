package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import ink.stroh.stfuok.testkit.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** CS7a1 test 7 (P8): the mock's playlists, and its mails, which only go to the log. */
class MockSourcesTest {
    @Test
    fun theTestChannelHasThreePlaylists() {
        val listing = assertIs<PlaylistListing.Listed>(MockPlaylistSource().list(AccountId("UC-stfu-ok-mock")))

        assertEquals(listOf("Testplaylist 1", "Testplaylist 2", "Testplaylist 3"), listing.playlists.map { it.title })
    }

    @Test
    fun aMailNotificationIsWrittenToTheLogAndNotSent() {
        val log = RecordingLogger()
        val notification = VideoNotification(NotificationEvent.UPLOAD_FINISHED, AccountId("UC-stfu-ok-mock"), "/videos/a.mp4", VideoDetails(title = "Folge 1"))

        val result = LoggedMail(log).send(notification, "ich@example.invalid")

        assertEquals(NotificationResult.Done, result)
        assertEquals(listOf("INFO Mock, not sent: a mail to ich@example.invalid about UPLOAD_FINISHED of \"Folge 1\""), log.entries)
    }
}
