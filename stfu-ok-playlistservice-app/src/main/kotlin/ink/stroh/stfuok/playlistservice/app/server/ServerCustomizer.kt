package ink.stroh.stfuok.playlistservice.app.server

import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import org.springframework.boot.web.server.ConfigurableWebServerFactory
import org.springframework.boot.web.server.WebServerFactoryCustomizer
import java.net.InetAddress

/** PS5 P4: port and listening address from the service settings. */
class ServerCustomizer(private val settings: ServiceSettings) : WebServerFactoryCustomizer<ConfigurableWebServerFactory> {
    override fun customize(factory: ConfigurableWebServerFactory) {
        factory.setPort(settings.port)
        // DEC Q308: without the opt-in only this computer reaches the service; null binds every interface.
        factory.setAddress(if (settings.reachableFromOtherComputers) null else InetAddress.getByName(LOOPBACK))
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
    }
}
