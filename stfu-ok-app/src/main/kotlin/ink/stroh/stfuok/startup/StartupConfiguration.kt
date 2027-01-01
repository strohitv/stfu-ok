package ink.stroh.stfuok.startup

import org.springframework.boot.ApplicationArguments
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class StartupConfiguration {

    @Bean
    fun runMode(arguments: ApplicationArguments): RunMode = RunModeResolver.resolve(arguments.sourceArgs.toList())
}
