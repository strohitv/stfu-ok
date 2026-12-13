package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.system.LogindShutdown
import ink.stroh.stfuok.adapter.system.ProcessHandleWatcher
import ink.stroh.stfuok.adapter.system.ShutdownChoice
import ink.stroh.stfuok.adapter.system.SystemEndActions
import ink.stroh.stfuok.startup.ApplicationExit
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ExecutorService

/** End actions and the process watcher of this system (ADD 8, DEC H1-H8), in every run mode. */
@Configuration(proxyBeanMethods = false)
class SystemConfiguration {

    @Bean
    fun applicationExit(context: ConfigurableApplicationContext): ApplicationExit = ApplicationExit(context)

    /** The shutdown is chosen once at startup and logged; closing the program closes the context first. */
    @Bean
    fun systemEndActions(exit: ApplicationExit): SystemEndActions {
        val shutdown = ShutdownChoice.choose(
            System.getProperty("os.name"),
            System.getenv(),
            { Files.isRegularFile(Path.of(it)) },
            { LogindShutdown.probe() },
            System.getLogger(SystemEndActions::class.java.name),
        )
        return SystemEndActions(shutdown, exit::exit)
    }

    /** Ended programs are reported on the core executor (DEC Q31h, H7). */
    @Bean
    fun processHandleWatcher(@Qualifier("coreExecutor") coreExecutor: ExecutorService): ProcessHandleWatcher =
        ProcessHandleWatcher(coreExecutor::execute)
}
