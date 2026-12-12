package ink.stroh.stfuok.testkit

class FakeDesktopNotificationContractTest : DesktopNotificationContract() {
    override val port = FakeDesktopNotificationPort()

    override fun breakTheSystem() {
        port.failing = "no notification service"
    }
}
