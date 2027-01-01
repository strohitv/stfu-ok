package ink.stroh.stfuok.startup

import org.springframework.boot.SpringApplication
import org.springframework.context.ConfigurableApplicationContext
import kotlin.system.exitProcess

/**
 * Closes the program (DEC H2): the Spring context first (adapters close, the database stays consistent), then the
 * JVM with the context's exit code through [halt]. Must not run on the core executor, which the closing waits for.
 */
class ApplicationExit(
    private val context: ConfigurableApplicationContext,
    private val halt: (Int) -> Unit = { exitProcess(it) },
) {
    fun exit() {
        halt(SpringApplication.exit(context))
    }
}
