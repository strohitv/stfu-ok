package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.testkit.DesktopNotificationContract

/** DEC E1: where nothing can be shown, notifications are taken and dropped. */
class NoOpDesktopNotificationsTest : DesktopNotificationContract() {
    override val port = NoOpDesktopNotifications
}
