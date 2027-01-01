package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.legacycsharp.FolderLegacyCSharpRuntime
import ink.stroh.stfuok.adapter.legacycsharp.HostBuild
import ink.stroh.stfuok.adapter.legacycsharp.LegacyCSharpHost
import ink.stroh.stfuok.adapter.persistence.DatabaseSettings
import ink.stroh.stfuok.core.application.LegacyCSharpSupport
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpRuntime
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import java.time.Duration

/** Legacy C# Support (DEC X12, CS3 P2): in one place, so that it can be removed later (DEC Q358). */
@Configuration(proxyBeanMethods = false)
class LegacyCSharpConfiguration {

    /**
     * CS5 P8, DEC Q372 (a): the host is built in the app data folder, beside stfu-ok.db (as the extra JARs, DEC Q87); each
     * run waits at most the script timeout (DEC Q84).
     */
    @Bean
    fun legacyCSharpRuntime(database: DatabaseSettings, @Value("\${stfuok.scripts.timeout}") timeout: Duration): LegacyCSharpRuntime {
        val build = HostBuild(database.sqliteFile.toAbsolutePath().parent.resolve("legacy-csharp"))
        return FolderLegacyCSharpRuntime(LegacyCSharpHost(build::hostExe, runTimeout = timeout))
    }

    @Bean
    fun legacyCSharpSupport(settings: LegacyCSharpSettingsRepository, runtime: LegacyCSharpRuntime): LegacyCSharpSupport =
        LegacyCSharpSupport(settings, runtime)

    /** Primary: the unprotected [LegacyCSharpSupport] is a port too, and callers must get the protected one. */
    @Bean
    @Primary
    fun legacyCSharpSupportPort(support: LegacyCSharpSupport): LegacyCSharpSupportPort =
        PermissionEnforcement.protect(LegacyCSharpSupportPort::class.java, support)
}
