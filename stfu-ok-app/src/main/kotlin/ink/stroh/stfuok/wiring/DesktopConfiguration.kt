package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.notifications.DesktopChoice
import ink.stroh.stfuok.notifications.NotificationsSession
import ink.stroh.stfuok.adapter.desktop.SystemDesktopNotifications
import ink.stroh.stfuok.adapter.desktop.taskbar.LauncherSession
import ink.stroh.stfuok.adapter.desktop.taskbar.SystemTaskbarProgress
import ink.stroh.stfuok.adapter.desktop.taskbar.TaskbarChoice
import ink.stroh.stfuok.startup.RunMode
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.awt.GraphicsEnvironment
import java.awt.SystemTray
import java.awt.Taskbar
import java.util.concurrent.Executors

/**
 * Desktop notifications (ADD 7, DEC E1, E5) and taskbar progress (spec/08, DEC G1-G5): the adapters for this system,
 * chosen once at startup, ended with the app.
 */
@Configuration(proxyBeanMethods = false)
class DesktopConfiguration {

    /** KB4 P3: the app's one tray icon, with its menu; it also carries the notifications on Windows and macOS. */
    @Bean
    fun appTray(): ink.stroh.stfuok.tray.AwtAppTray = ink.stroh.stfuok.tray.AwtAppTray()

    /** DEC Q371 (a): the tray of the main window: on Linux a StatusNotifierItem where a host shows it, else the AWT one. */
    @Bean
    fun systemAppTray(appTray: ink.stroh.stfuok.tray.AwtAppTray): ink.stroh.stfuok.tray.SystemAppTray =
        ink.stroh.stfuok.tray.SystemAppTray(System.getProperty("os.name").startsWith("Linux"), ink.stroh.stfuok.tray.SniAppTray("stfu-ok"), appTray)

    @Bean(destroyMethod = "close")
    fun systemDesktopNotifications(appTray: ink.stroh.stfuok.tray.AwtAppTray): SystemDesktopNotifications {
        val choice = DesktopChoice.choose(
            System.getProperty("os.name"),
            GraphicsEnvironment.isHeadless(),
            SystemTray::isSupported,
            { NotificationsSession.open() },
            System.getLogger(SystemDesktopNotifications::class.java.name),
        )
        val thread = Thread.ofPlatform().name("desktop-notifications").daemon(true).factory()
        return SystemDesktopNotifications(choice, Executors.newSingleThreadExecutor(thread), { appTray })
    }

    /** Only the desktop run mode touches AWT or the bus; the .desktop file name comes from packaging (DEC G4). */
    @Bean(destroyMethod = "close")
    fun systemTaskbarProgress(runMode: RunMode, @Value("\${stfuok.taskbar.desktop-file:stfu-ok.desktop}") desktopFile: String): SystemTaskbarProgress {
        val choice = TaskbarChoice.choose(
            System.getProperty("os.name"),
            runMode == RunMode.DESKTOP,
            GraphicsEnvironment.isHeadless(),
            { feature -> Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(feature) },
            { LauncherSession.open() },
            System.getLogger(SystemTaskbarProgress::class.java.name),
        )
        val thread = Thread.ofPlatform().name("taskbar-progress").daemon(true).factory()
        return SystemTaskbarProgress(choice, desktopFile, Executors.newSingleThreadExecutor(thread))
    }
}
