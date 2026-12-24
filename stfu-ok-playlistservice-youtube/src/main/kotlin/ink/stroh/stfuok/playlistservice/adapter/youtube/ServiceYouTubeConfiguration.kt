package ink.stroh.stfuok.playlistservice.adapter.youtube

import com.google.api.client.http.javanet.NetHttpTransport
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import org.springframework.context.annotation.Bean
import org.springframework.core.env.Environment
import java.nio.file.Path
import java.time.Clock

/**
 * PS4 P9: the service's YouTube port for PS5 to import (no auto-configuration). The client data come from the
 * environment variables or the client file property (P2); without them the start is refused.
 *
 * Deliberately no @Configuration: stfu-ok scans ink.stroh.stfuok and must never pick it up; PS5 brings it in with
 * @Import, which still runs its @Bean methods.
 */
class ServiceYouTubeConfiguration {

    @Bean
    fun youTubePort(environment: Environment, tokens: TokenStore, clock: Clock): GoogleYouTube {
        val variables = listOf(ServiceClientSource.CLIENT_ID, ServiceClientSource.CLIENT_SECRET)
            .mapNotNull { name -> environment.getProperty(name)?.let { name to it } }.toMap()
        val clientFile = environment.getProperty(ServiceClientSource.CLIENT_FILE_PROPERTY)?.let(Path::of)
        val client = when (val lookup = ServiceClientSource(variables, clientFile).lookup()) {
            is ClientLookup.Configured -> lookup.client
            is ClientLookup.NotConfigured -> throw IllegalStateException(
                "The playlist service has no Google client (${lookup.reason}). Set ${ServiceClientSource.CLIENT_ID} and " +
                    "${ServiceClientSource.CLIENT_SECRET}, or ${ServiceClientSource.CLIENT_FILE_PROPERTY} to the client JSON file.",
            )
        }
        // HttpURLConnection follows the JVM's proxy selector, so the system's proxy settings apply (PS4 P8).
        return GoogleYouTube(client, tokens, NetHttpTransport(), clock)
    }
}
