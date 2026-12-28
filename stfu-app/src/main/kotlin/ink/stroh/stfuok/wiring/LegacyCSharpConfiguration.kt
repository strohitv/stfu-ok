package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.legacycsharp.FolderLegacyCSharpRuntime
import ink.stroh.stfuok.core.application.LegacyCSharpSupport
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpRuntime
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary

/** Legacy C# Support (DEC X12, CS3 P2): in one place, so that it can be removed later (DEC Q358). */
@Configuration(proxyBeanMethods = false)
class LegacyCSharpConfiguration {

    @Bean
    fun legacyCSharpRuntime(): LegacyCSharpRuntime = FolderLegacyCSharpRuntime()

    @Bean
    fun legacyCSharpSupport(settings: LegacyCSharpSettingsRepository, runtime: LegacyCSharpRuntime): LegacyCSharpSupport =
        LegacyCSharpSupport(settings, runtime)

    /** Primary: the unprotected [LegacyCSharpSupport] is a port too, and callers must get the protected one. */
    @Bean
    @Primary
    fun legacyCSharpSupportPort(support: LegacyCSharpSupport): LegacyCSharpSupportPort =
        PermissionEnforcement.protect(LegacyCSharpSupportPort::class.java, support)
}
