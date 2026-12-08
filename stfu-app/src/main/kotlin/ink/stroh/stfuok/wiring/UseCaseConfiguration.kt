package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** Creates the use cases of the framework-free core as beans behind their inbound ports. */
@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

    @Bean
    fun watchPathPort(repository: WatchPathRepository): WatchPathPort = WatchPathService(repository)
}
