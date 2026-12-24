package ink.stroh.stfuok.playlistservice.testapp

import ink.stroh.stfuok.playlistservice.core.application.ChannelService
import ink.stroh.stfuok.playlistservice.core.application.TaskEngine
import ink.stroh.stfuok.playlistservice.core.application.TaskService
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
import ink.stroh.stfuok.playlistservice.testkit.FixedRandom
import ink.stroh.stfuok.playlistservice.testkit.InMemoryChannelRepository
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTaskRepository
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.ManualScheduler
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import java.time.Instant

/** The real use cases on the testkit's fakes, for the API slices (no database, no Google, manual timer). */
@TestConfiguration(proxyBeanMethods = false)
class CoreTestConfiguration {
    @Bean
    fun clock() = MutableClock(Instant.parse("2026-12-24T10:00:00Z"))

    @Bean
    fun fakeYouTube() = FakeYouTube()

    @Bean
    fun channelRepository() = InMemoryChannelRepository()

    @Bean
    fun taskRepository() = InMemoryTaskRepository()

    @Bean
    fun tokenStore() = InMemoryTokenStore()

    @Bean
    fun scheduler(clock: MutableClock) = ManualScheduler(clock)

    @Bean
    fun taskEngine(tasks: InMemoryTaskRepository, channels: InMemoryChannelRepository, youTube: FakeYouTube, scheduler: ManualScheduler, clock: MutableClock) =
        TaskEngine(tasks, channels, youTube, scheduler, clock, FixedRandom(0))

    @Bean
    fun channelPort(youTube: FakeYouTube, channels: InMemoryChannelRepository, tokens: InMemoryTokenStore, tasks: InMemoryTaskRepository, engine: TaskEngine): ChannelPort =
        ChannelService(youTube, channels, tokens, tasks, engine)

    @Bean
    fun taskPort(channels: InMemoryChannelRepository, tasks: InMemoryTaskRepository, clock: MutableClock, engine: TaskEngine): TaskPort =
        TaskService(channels, tasks, clock, engine)
}
