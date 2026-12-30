package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.MailNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import ink.stroh.stfuok.core.port.outbound.VideoNotification

/** CS7a1 P8 (DEC Q391): three made-up playlists for every channel of the mock. */
class MockPlaylistSource : PlaylistSourcePort {
    override fun list(accountId: AccountId): PlaylistListing =
        PlaylistListing.Listed((1..3).map { Playlist("PL-stfu-ok-mock-$it", "Testplaylist $it", null) })
}

/** CS7a1 P8 (DEC Q391): a mail notification is only written to [log]; nothing is sent. */
class LoggedMail(private val log: System.Logger = System.getLogger(LoggedMail::class.java.name)) : MailNotificationPort {
    override fun send(notification: VideoNotification, receiver: String): NotificationResult {
        log.log(
            System.Logger.Level.INFO, "Mock, not sent: a mail to {0} about {1} of \"{2}\"",
            receiver, notification.event.name, notification.details.title,
        )
        return NotificationResult.Done
    }
}
