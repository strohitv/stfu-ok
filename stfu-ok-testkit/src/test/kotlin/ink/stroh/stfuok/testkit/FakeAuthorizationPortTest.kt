package ink.stroh.stfuok.testkit

class FakeAuthorizationPortTest : AuthorizationPortContract() {
    private val port = FakeAuthorizationPort(channel, mailAddress)

    override fun createPort() = port

    override fun consentInBrowser(authorizationUrl: String) = port.consent()

    override fun consentWithoutRedirect(authorizationUrl: String) = FakeAuthorizationPort.CONSENTED
}
