package ink.stroh.stfuok.playlistservice.client

import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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

    @Test
    fun anHttpsAddressKeepsItsPortAndPrefixForAReverseProxy() {
        assertEquals(URI("https://example.org/api/v1/version"), versionUri("https://example.org"))
        assertEquals(URI("https://example.org/api/v1/version"), versionUri("https://example.org/"))
        assertEquals(URI("https://example.org:8443/playlistservice/api/v1/version"), versionUri("https://example.org:8443/playlistservice/"))
        assertEquals(URI("https://example.org:8443/playlistservice/api/v1/version"), versionUri("https://example.org:8443/playlistservice"))
        assertEquals(URI("https://example.org/a/b/api/v1/version"), versionUri("HTTPS://example.org/a/b"))
    }

    @Test
    fun plainHttpOtherSchemesAndPartsAnApiAddressCannotHaveAreRefused() {
        listOf(
            "", "   ", "http://pi.local", "ftp://pi.local", "pi.local:0", "pi.local:65536", "pi.local:x",
            "user:pw@pi.local", "https://user@pi.local", "pi.local/?a=b", "https://pi.local/#top", "pi local",
            "https://", "https:///prefix",
        ).forEach { assertNull(ServiceAddress.parse(it), "<$it> was accepted") }
    }
}
