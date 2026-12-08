package ink.stroh.stfuok

import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import ink.stroh.stfuok.testkit.InMemoryWatchPathRepository
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean

/** The in-memory fakes of the testkit as outbound adapters of a test application context. */
@TestConfiguration(proxyBeanMethods = false)
class FakeOutboundAdapters {

    @Bean
    fun watchPathRepository(): WatchPathRepository = InMemoryWatchPathRepository()
}
