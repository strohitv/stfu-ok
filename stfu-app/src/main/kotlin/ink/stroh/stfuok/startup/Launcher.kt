package ink.stroh.stfuok.startup

import java.util.Properties

/**
 * Entry logic behind main(): lets the proxy settings of the operating system apply to every HTTP connection
 * (spec/05 "Network", DEC Q99) unless the JVM was told otherwise, then passes the command line on to the
 * application start.
 */
object Launcher {
    fun launch(args: Array<String>, properties: Properties = System.getProperties(), start: (Array<String>) -> Unit) {
        if (properties.getProperty(SYSTEM_PROXIES) == null) properties.setProperty(SYSTEM_PROXIES, "true")
        start(args)
    }

    private const val SYSTEM_PROXIES = "java.net.useSystemProxies"
}
