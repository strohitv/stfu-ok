package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.desktop.taskbar.SystemTaskbarProgress
import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.host.MainWindow
import ink.stroh.stfuok.adapter.ui.host.SwingHostFrame
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.startup.ApplicationExit
import ink.stroh.stfuok.startup.DesktopUiStart
import ink.stroh.stfuok.startup.RunMode
import org.springframework.beans.factory.BeanFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.beans.factory.config.ConfigurableBeanFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationListener
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Scope

/**
 * The desktop UI (spec/04, spec/12, DEC Q132-Q138): one UI language, the German base bundle, FXML views with
 * prototype controllers from this context, and the main window in its Swing host, opened when the app is ready.
 */
@Configuration(proxyBeanMethods = false)
class UiConfiguration {

    /** The one place of the UI language, German until a second language exists (DEC Q3, Q137). */
    @Bean
    fun uiLanguage(): UiLanguage = UiLanguage("de")

    @Bean
    fun uiMessages(language: UiLanguage): UiMessages = UiMessages.load(language, UiMessages.BASE_NAME)

    @Bean
    fun springControllers(beans: BeanFactory): SpringControllers = SpringControllers(beans)

    @Bean
    fun fxmlViews(messages: UiMessages, controllers: SpringControllers): FxmlViews = FxmlViews(messages, controllers = controllers)

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun mainController(): MainController = MainController()

    @Bean
    fun desktopUiStart(
        runMode: RunMode,
        @Value("\${stfu.ui.enabled:true}") enabled: Boolean,
        window: ObjectProvider<MainWindow>,
        exit: ApplicationExit,
    ): DesktopUiStart = DesktopUiStart(
        runMode == RunMode.DESKTOP && enabled,
        { window.getObject().open() },
        exit::exit,
        Thread.ofPlatform().name("stfu-exit").factory(),
    )

    /** Closing the main window closes the app; the shown window carries the taskbar progress on Windows (DEC G2). */
    @Bean(destroyMethod = "close")
    fun mainWindow(messages: UiMessages, views: FxmlViews, start: DesktopUiStart, taskbar: SystemTaskbarProgress): MainWindow =
        MainWindow(messages, views, SwingHostFrame(onShown = taskbar::attach), start::closeRequested)

    @Bean
    fun desktopUiReady(start: DesktopUiStart): ApplicationListener<ApplicationReadyEvent> = ApplicationListener { start.ready() }
}
