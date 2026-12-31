package ink.stroh.stfuok.startup

import kotlin.system.exitProcess
import java.util.Properties

/**
 * Entry logic behind main(): lets the proxy settings of the operating system apply to every HTTP connection
 * (spec/05 "Network", DEC Q99) and keeps AWT out of headless mode for the desktop (Spring Boot would set it, DEC E1)
 * unless the JVM was told otherwise, then passes the command line on to the application start.
 */
object Launcher {
    fun launch(
        args: Array<String>,
        properties: Properties = System.getProperties(),
        instance: () -> AutoCloseable? = { AutoCloseable { } },
        exit: (Int) -> Unit = { exitProcess(it) },
        start: (Array<String>) -> Unit,
    ) {
        if (properties.getProperty(SYSTEM_PROXIES) == null) properties.setProperty(SYSTEM_PROXIES, "true")
        if (properties.getProperty(HEADLESS) == null) properties.setProperty(HEADLESS, "false")
        // DEC Q229, X2: a second start shows the running app and ends before Spring starts.
        if (instance() == null) return exit(0)
        start(args)
    }

    private const val SYSTEM_PROXIES = "java.net.useSystemProxies"
    private const val HEADLESS = "java.awt.headless"
}
