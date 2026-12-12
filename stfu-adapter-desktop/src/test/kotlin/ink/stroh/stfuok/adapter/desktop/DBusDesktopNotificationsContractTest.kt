package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.testkit.DesktopNotificationContract
import ink.stroh.stfuok.testkit.ManualExecutorService
import ink.stroh.stfuok.testkit.RecordingLogger
import org.freedesktop.dbus.errors.NoReply
import org.junit.jupiter.api.AfterEach

class DBusDesktopNotificationsContractTest : DesktopNotificationContract() {
    private val bus = DBusDesktopNotificationsTest.FakeNotificationsBus()
    private val executor = ManualExecutorService()

    override val port = DBusDesktopNotifications(bus, executor, RecordingLogger())

    override fun breakTheSystem() {
        bus.failing = NoReply("no reply within the timeout")
    }

    /** The background work runs too, so a failure there would surface here. */
    @AfterEach
    fun runTheBackgroundWork() = executor.runAll()
}
