package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.persistence.DatabaseSettings
import ink.stroh.stfuok.adapter.script.KotlinScriptPort
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

/** The Kotlin script runtime (spec/04 Scripting, DEC Q83-Q87). */
@Configuration(proxyBeanMethods = false)
class ScriptConfiguration {

    /** Relative extra JAR paths are resolved against the app data folder, beside stfu-ok.db (DEC Q87). */
    @Bean
    fun scriptPort(database: DatabaseSettings, @Value("\${stfuok.scripts.timeout}") timeout: Duration): ScriptPort =
        KotlinScriptPort(database.sqliteFile.toAbsolutePath().parent, timeout)
}
