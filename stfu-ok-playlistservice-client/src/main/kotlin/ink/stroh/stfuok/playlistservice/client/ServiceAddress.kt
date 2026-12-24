package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.Api
import java.net.URI
import java.net.URISyntaxException

/** PS6 P4: the base of the service's API, from what the user typed. */
class ServiceAddress private constructor(private val base: URI) {

    /** The address of an API [path] such as "/version". */
    fun api(path: String): URI = URI("$base${Api.BASE}$path")

    override fun toString() = base.toString()

    companion object {
        /** The service's own port (PS5 P4), used when the address names only a host. */
        const val DEFAULT_PORT = 45892

        /**
         * The address, or null when [text] is no address the client may use: "host" or "host:port" means HTTPS on
         * [DEFAULT_PORT] or that port; "https://host[:port][/prefix]" is used as given (a reverse proxy, DEC Q307).
         */
        fun parse(text: String): ServiceAddress? {
            val trimmed = text.trim()
            val withScheme = SCHEME.find(trimmed) != null
            val uri = try {
                URI(if (withScheme) trimmed else "https://$trimmed")
            } catch (_: URISyntaxException) {
                return null
            }
            val usable = uri.scheme.equals("https", ignoreCase = true) && uri.host != null && uri.rawUserInfo == null &&
                uri.rawQuery == null && uri.rawFragment == null && (uri.port == -1 || uri.port in 1..65535)
            if (!usable) return null
            val port = if (uri.port == -1 && !withScheme) DEFAULT_PORT else uri.port
            val prefix = uri.rawPath.orEmpty().trimEnd('/').ifEmpty { null }
            return ServiceAddress(URI("https", null, uri.host, port, prefix, null, null))
        }

        private val SCHEME = Regex("^[A-Za-z][A-Za-z0-9+.-]*://")
    }
}
