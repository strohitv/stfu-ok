package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Creates the use cases of the framework-free core as beans behind their
 * inbound ports. Every inbound port is wrapped by PermissionEnforcement, the
 * one place that checks the caller's permissions.
 */
@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

    @Bean
    fun watchPathPort(repository: WatchPathRepository): WatchPathPort =
        PermissionEnforcement.protect(WatchPathPort::class.java, WatchPathService(repository))
}
