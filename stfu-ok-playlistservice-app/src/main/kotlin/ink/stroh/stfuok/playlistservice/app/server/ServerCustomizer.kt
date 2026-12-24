package ink.stroh.stfuok.playlistservice.app.server

import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import ink.stroh.stfuok.playlistservice.app.tls.TlsMaterial
import org.springframework.boot.ssl.DefaultSslBundleRegistry
import org.springframework.boot.ssl.SslBundle
import org.springframework.boot.ssl.SslStoreBundle
import org.springframework.boot.web.server.ConfigurableWebServerFactory
import org.springframework.boot.web.server.Ssl
import org.springframework.boot.web.server.WebServerFactoryCustomizer
import java.net.InetAddress
import java.security.KeyStore

/** PS5 P4, P6: port, listening address and HTTPS from the service settings. */
class ServerCustomizer(private val settings: ServiceSettings, private val tls: TlsMaterial) : WebServerFactoryCustomizer<ConfigurableWebServerFactory> {
    override fun customize(factory: ConfigurableWebServerFactory) {
        factory.setPort(settings.port)
        // DEC Q308: without the opt-in only this computer reaches the service; null binds every interface.
        factory.setAddress(if (settings.reachableFromOtherComputers) null else InetAddress.getByName(LOOPBACK))
        // P6: HTTPS only, with the given or the self-signed certificate.
        factory.setSsl(Ssl.forBundle(BUNDLE))
        factory.setSslBundles(DefaultSslBundleRegistry(BUNDLE, SslBundle.of(SslStoreBundle.of(keyStore(), STORE_PASSWORD, null))))
    }

    /** An in-memory store for Tomcat; its password protects nothing on disk. */
    private fun keyStore(): KeyStore = KeyStore.getInstance("PKCS12").apply {
        load(null, null)
        setKeyEntry(BUNDLE, tls.privateKey, STORE_PASSWORD.toCharArray(), arrayOf(tls.certificate))
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        const val BUNDLE = "playlistservice"
        val STORE_PASSWORD: String = java.util.UUID.randomUUID().toString()
    }
}
