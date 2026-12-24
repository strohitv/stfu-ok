package ink.stroh.stfuok.playlistservice.app.engine

import ink.stroh.stfuok.playlistservice.adapter.credentials.ServiceCredentialsConfiguration
import ink.stroh.stfuok.playlistservice.adapter.persistence.ServicePersistenceConfiguration
import ink.stroh.stfuok.playlistservice.adapter.youtube.ServiceYouTubeConfiguration
import ink.stroh.stfuok.playlistservice.core.application.ChannelService
import ink.stroh.stfuok.playlistservice.core.application.TaskEngine
import ink.stroh.stfuok.playlistservice.core.application.TaskService
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import org.springframework.context.SmartLifecycle
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import java.time.Clock
import java.util.random.RandomGenerator

/**
 * PS5 P10: the core of the playlist service with its adapters (PS3, PS4). The ports the API uses run every call on
 * the one service thread, which also runs the task timer (PS2 P7).
 */
@Configuration(proxyBeanMethods = false)
@Import(ServicePersistenceConfiguration::class, ServiceCredentialsConfiguration::class, ServiceYouTubeConfiguration::class)
class ServiceCoreConfiguration {

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean(destroyMethod = "close")
    fun serviceThread(): ServiceThread = ServiceThread()

    @Bean
    fun taskEngine(tasks: TaskRepository, channels: ChannelRepository, youTube: YouTubePort, thread: ServiceThread, clock: Clock): TaskEngine =
        TaskEngine(tasks, channels, youTube, thread, clock, RandomGenerator.getDefault())

    @Bean
    fun taskPort(channels: ChannelRepository, tasks: TaskRepository, clock: Clock, engine: TaskEngine, thread: ServiceThread): TaskPort =
        SerialTaskPort(TaskService(channels, tasks, clock, engine), thread)

    @Bean
    fun channelPort(youTube: YouTubePort, channels: ChannelRepository, tokens: TokenStore, tasks: TaskRepository, engine: TaskEngine, thread: ServiceThread): ChannelPort =
        SerialChannelPort(ChannelService(youTube, channels, tokens, tasks, engine), thread)

    /** DEC Q300: once the context is ready, the tasks that became due while the service was off run, on the service thread. */
    @Bean
    fun serviceStart(engine: TaskEngine, thread: ServiceThread): SmartLifecycle = object : SmartLifecycle {
        @Volatile
        private var running = false

        override fun start() {
            thread.call { engine.start() }
            running = true
        }

        override fun stop() {
            running = false
        }

        override fun isRunning() = running
    }
}
