package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.instance.SingleInstance
import java.util.Properties
import kotlin.system.exitProcess

/**
 * Entry logic behind main() (DEC Q302, X2): the OS proxy settings apply, AWT stays out of headless mode, and one
 * control program runs per folder; a second start tells the running one to show itself and ends with exit code 0
 * before Spring starts. The answer is the held instance, null after such a hand-over.
 */
object ControlLauncher {
    fun launch(
        args: Array<String>,
        properties: Properties = System.getProperties(),
        env: Map<String, String> = System.getenv(),
        onShow: () -> Unit,
        exit: (Int) -> Unit = { exitProcess(it) },
        start: (Array<String>) -> Unit,
    ): AutoCloseable? {
        if (properties.getProperty(SYSTEM_PROXIES) == null) properties.setProperty(SYSTEM_PROXIES, "true")
        if (properties.getProperty(HEADLESS) == null) properties.setProperty(HEADLESS, "false")
        val folder = ControlFolder.ensure(ControlFolder.of(args, properties.getProperty("os.name").orEmpty(), properties.getProperty("user.home").orEmpty(), env))
        val held = SingleInstance(folder).claim(onShow) ?: return null.also { exit(0) }
        start(args)
        return held
    }

    private const val SYSTEM_PROXIES = "java.net.useSystemProxies"
    private const val HEADLESS = "java.awt.headless"
}
