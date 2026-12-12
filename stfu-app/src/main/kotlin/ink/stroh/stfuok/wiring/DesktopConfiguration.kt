package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.desktop.DesktopChoice
import ink.stroh.stfuok.adapter.desktop.NotificationsSession
import ink.stroh.stfuok.adapter.desktop.SystemDesktopNotifications
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.awt.GraphicsEnvironment
import java.awt.SystemTray
import java.util.concurrent.Executors

/** Desktop notifications (ADD 7, DEC E1, E5): the adapter for this system, chosen once at startup, ended with the app. */
@Configuration(proxyBeanMethods = false)
class DesktopConfiguration {

    @Bean(destroyMethod = "close")
    fun systemDesktopNotifications(): SystemDesktopNotifications {
        val choice = DesktopChoice.choose(
            System.getProperty("os.name"),
            GraphicsEnvironment.isHeadless(),
            SystemTray::isSupported,
            { NotificationsSession.open() },
            System.getLogger(SystemDesktopNotifications::class.java.name),
        )
        val thread = Thread.ofPlatform().name("desktop-notifications").daemon(true).factory()
        return SystemDesktopNotifications(choice, Executors.newSingleThreadExecutor(thread))
    }
}
