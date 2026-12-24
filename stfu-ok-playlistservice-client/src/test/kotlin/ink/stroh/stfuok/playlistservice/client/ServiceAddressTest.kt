package ink.stroh.stfuok.playlistservice.client

import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS6 items 3-5, P4: the address forms of a service on this computer, the LAN, the internet or behind a proxy (X9). */
class ServiceAddressTest {
    private fun versionUri(address: String) = ServiceAddress.parse(address)?.api("/version")

    @Test
    fun aHostAloneOrWithAPortMeansHttpsOnTheServicePort() {
        assertEquals(URI("https://pi.local:45892/api/v1/version"), versionUri("pi.local"))
        assertEquals(URI("https://192.168.1.20:9000/api/v1/version"), versionUri("192.168.1.20:9000"))
        assertEquals(URI("https://[::1]:45892/api/v1/version"), versionUri("[::1]"))
        assertEquals(URI("https://[::1]:8443/api/v1/version"), versionUri("[::1]:8443"))
        assertEquals(URI("https://localhost:45892/api/v1/version"), versionUri("  localhost "))
    }
}
