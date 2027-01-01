package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.testkit.DesktopNotificationContract
import ink.stroh.stfuok.testkit.RecordingLogger

/** The tray adapter on a fake tray; its work runs right away here, so a failure there would surface. */
class TrayDesktopNotificationsContractTest : DesktopNotificationContract() {
    private val tray = TrayDesktopNotificationsTest.FakeTray()

    override val port = TrayDesktopNotifications(tray, { it.run() }, RecordingLogger())

    override fun breakTheSystem() {
        tray.refusing = UnsupportedOperationException("no system tray")
    }
}
