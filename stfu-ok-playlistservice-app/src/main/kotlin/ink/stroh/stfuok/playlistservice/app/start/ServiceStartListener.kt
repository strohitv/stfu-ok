package ink.stroh.stfuok.playlistservice.app.start

import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent
import org.springframework.boot.context.event.ApplicationFailedEvent
import org.springframework.context.ApplicationEvent
import org.springframework.context.event.ContextClosedEvent
import org.springframework.context.event.GenericApplicationListener
import org.springframework.core.Ordered
import org.springframework.core.ResolvableType

/**
 * Runs [ServiceEnvironmentPreparation] first of all, before Spring Boot sets up its logging (which needs the log file
 * of the instance folder), and gives the instance folder free when the context closes or the start fails.
 */
class ServiceStartListener(private val preparation: ServiceEnvironmentPreparation) : GenericApplicationListener {

    override fun supportsEventType(eventType: ResolvableType): Boolean =
        listOf(ApplicationEnvironmentPreparedEvent::class.java, ApplicationFailedEvent::class.java, ContextClosedEvent::class.java)
            .any { it.isAssignableFrom(eventType.toClass()) }

    override fun onApplicationEvent(event: ApplicationEvent) {
        when (event) {
            is ApplicationEnvironmentPreparedEvent -> preparation.prepare(event.environment)
            is ApplicationFailedEvent, is ContextClosedEvent -> preparation.release()
        }
    }

    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE
}
