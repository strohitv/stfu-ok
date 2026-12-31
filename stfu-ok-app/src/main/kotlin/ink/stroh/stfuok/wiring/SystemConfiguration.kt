package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.system.CoreExecutorScheduler
import ink.stroh.stfuok.adapter.system.EndCommandRunner
import ink.stroh.stfuok.adapter.system.LogindShutdown
import ink.stroh.stfuok.adapter.system.ProcessHandleWatcher
import ink.stroh.stfuok.adapter.system.ShutdownChoice
import ink.stroh.stfuok.adapter.system.SystemEndActions
import ink.stroh.stfuok.startup.ApplicationExit
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ExecutorService

/** End actions and the process watcher of this system (ADD 8, DEC H1-H8), in every run mode. */
@Configuration(proxyBeanMethods = false)
class SystemConfiguration {

    @Bean
    fun applicationExit(context: ConfigurableApplicationContext): ApplicationExit = ApplicationExit(context)

    /** The shutdown is chosen once at startup and logged; closing the program closes the context first. */
    /** DEC I5, I8: in the user's home folder; the output of a command that outlives the app goes beside the app's log. */
    @Bean
    fun endCommandRunner(environment: Environment): EndCommandRunner {
        val logs = environment.getProperty("logging.file.path")?.let { Path.of(it) }
            ?: environment.getProperty("logging.file.name")?.let { Path.of(it).toAbsolutePath().parent }
            ?: Path.of(System.getProperty("user.home"))
        return EndCommandRunner(System.getProperty("os.name"), Path.of(System.getProperty("user.home")), logs.toAbsolutePath())
    }

    @Bean
    fun systemEndActions(exit: ApplicationExit, commands: EndCommandRunner): SystemEndActions {
        val shutdown = ShutdownChoice.choose(
            System.getProperty("os.name"),
            System.getenv(),
            { Files.isRegularFile(Path.of(it)) },
            { LogindShutdown.probe() },
            System.getLogger(SystemEndActions::class.java.name),
        )
        return SystemEndActions(shutdown, exit::exit, commands)
    }

    /** Ended programs are reported on the core executor (DEC Q31h, H7). */
    @Bean
    fun processHandleWatcher(@Qualifier("coreExecutor") coreExecutor: ExecutorService): ProcessHandleWatcher =
        ProcessHandleWatcher(coreExecutor::execute)

    /** Delayed core tasks: a timer thread hands them to the core executor (DEC L1, Q31h); closed before it. */
    @Bean(destroyMethod = "close")
    fun coreExecutorScheduler(@Qualifier("coreExecutor") coreExecutor: ExecutorService): CoreExecutorScheduler =
        CoreExecutorScheduler(coreExecutor)
}
