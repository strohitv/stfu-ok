package ink.stroh.stfuok.startup

import ink.stroh.stfuok.adapter.ui.templates.TemplatesController
import ink.stroh.stfuok.adapter.ui.templates.TemplatesDialogs
import ink.stroh.stfuok.adapter.ui.paths.PathsDialogController
import ink.stroh.stfuok.adapter.ui.paths.PathsDialogs
import ink.stroh.stfuok.adapter.ui.archive.ArchiveController
import ink.stroh.stfuok.adapter.ui.paths.PathsController
import ink.stroh.stfuok.adapter.ui.run.ProcessesController
import ink.stroh.stfuok.adapter.ui.run.RunControlController
import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.account.Browser
import ink.stroh.stfuok.adapter.ui.account.SignInController
import ink.stroh.stfuok.adapter.ui.settings.SettingsController
import ink.stroh.stfuok.adapter.ui.settings.SettingsDialogs
import ink.stroh.stfuok.adapter.ui.account.SignInDialogs
import ink.stroh.stfuok.adapter.ui.account.SystemBrowser
import org.springframework.beans.factory.ObjectProvider
import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.QueueController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitController
import ink.stroh.stfuok.wiring.SpringControllers
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame

/** The desktop UI wiring (spec/04, DEC Q134-Q137); the window stays closed in tests (stfuok.ui.enabled=false). */
@SpringBootTest
@Import(FakeOutboundAdapters::class)
class DesktopUiIT {
    @Autowired
    lateinit var controllers: SpringControllers

    @Autowired
    lateinit var messages: UiMessages

    @Test
    fun controllersComeFromTheSpringContextAsNewInstances() {
        val first = controllers(MainController::class.java)

        assertIs<MainController>(first)
        assertNotSame(first, controllers(MainController::class.java))
    }

    @Autowired
    lateinit var uiSettings: ink.stroh.stfuok.core.port.outbound.UiSettingsRepository

    /** DEC X3, Q241 (replaces German only, Q3): the stored language, else German on a German system, else English. */
    @Test
    fun theUiSpeaksTheLanguageChosenAtStart() {
        val expected = ink.stroh.stfuok.adapter.ui.i18n.UiLanguage.atStart(uiSettings.load().language, java.util.Locale.getDefault())

        assertEquals(expected.tag, messages.locale.language)
        assertEquals("Strohis Toolset For Uploads - On Kotlin", messages.text("main.title"))
    }

    /** DEC Q144: the queue view's controller is a prototype with the real ports; components get the app's bundle. */
    @Test
    fun theQueueControllerComesFromTheContextAndComponentsSpeakTheAppLanguage() {
        val first = controllers(QueueController::class.java)

        assertIs<QueueController>(first)
        assertNotSame(first, controllers(QueueController::class.java))
        assertSame(messages.bundle, UiBundle.current)
    }

    /** DEC Q152, S1: the speed limit row's controller is a prototype from the context. */
    @Test
    fun theSpeedLimitControllerComesFromTheContext() {
        val first = controllers(SpeedLimitController::class.java)

        assertIs<SpeedLimitController>(first)
        assertNotSame(first, controllers(SpeedLimitController::class.java))
    }

    /** DEC Q161: the paths tab's controller is a prototype from the context. */
    @Test
    fun thePathsControllerComesFromTheContext() {
        val first = controllers(PathsController::class.java)

        assertIs<PathsController>(first)
        assertNotSame(first, controllers(PathsController::class.java))
    }

    /** DEC Q205, Q212: the run controls' and the process dialog's controllers are prototypes from the context. */
    @Test
    fun theRunControlsComeFromTheContext() {
        val first = controllers(RunControlController::class.java)

        assertIs<RunControlController>(first)
        assertNotSame(first, controllers(RunControlController::class.java))
        assertNotSame(controllers(ProcessesController::class.java), controllers(ProcessesController::class.java))
    }

    /** DEC W1: the add-videos dialog's and the template choice's controllers are prototypes from the context. */
    @Test
    fun theAddVideosControllersComeFromTheContext() {
        assertNotSame(controllers(ink.stroh.stfuok.adapter.ui.addvideos.AddVideosController::class.java), controllers(ink.stroh.stfuok.adapter.ui.addvideos.AddVideosController::class.java))
        assertNotSame(controllers(ink.stroh.stfuok.adapter.ui.addvideos.SelectTemplateController::class.java), controllers(ink.stroh.stfuok.adapter.ui.addvideos.SelectTemplateController::class.java))
    }

    /** DEC W2: the edit-video dialog's controller is a prototype from the context. */
    @Test
    fun theEditVideoControllerComesFromTheContext() {
        assertNotSame(controllers(ink.stroh.stfuok.adapter.ui.editvideo.EditVideoController::class.java), controllers(ink.stroh.stfuok.adapter.ui.editvideo.EditVideoController::class.java))
    }

    /** DEC W3: the Updater views' controllers are prototypes from the context. */
    @Test
    fun theUpdaterControllersComeFromTheContext() {
        assertNotSame(controllers(ink.stroh.stfuok.adapter.ui.update.UpdateController::class.java), controllers(ink.stroh.stfuok.adapter.ui.update.UpdateController::class.java))
        assertNotSame(controllers(ink.stroh.stfuok.adapter.ui.update.ReleaseNotesController::class.java), controllers(ink.stroh.stfuok.adapter.ui.update.ReleaseNotesController::class.java))
    }

    /** DEC Q237: the template recycle bin's controller is a prototype from the context. */
    @Test
    fun theTemplateBinControllerComesFromTheContext() {
        assertNotSame(controllers(ink.stroh.stfuok.adapter.ui.templatebin.TemplateBinController::class.java), controllers(ink.stroh.stfuok.adapter.ui.templatebin.TemplateBinController::class.java))
    }

    /** DEC Q198: the archive tab's controller is a prototype from the context. */
    @Test
    fun theArchiveControllerComesFromTheContext() {
        val first = controllers(ArchiveController::class.java)

        assertIs<ArchiveController>(first)
        assertNotSame(first, controllers(ArchiveController::class.java))
    }

    /** DEC Q161, T6: the paths dialog's controller is a prototype; its opener is one bean. */
    @Test
    fun thePathsDialogComesFromTheContext() {
        val first = controllers(PathsDialogController::class.java)

        assertIs<PathsDialogController>(first)
        assertNotSame(first, controllers(PathsDialogController::class.java))
        assertNotNull(pathsDialogs)
    }

    /** DEC Q171: the templates window's controller is a prototype; its opener is one bean. */
    @Test
    fun theTemplatesWindowComesFromTheContext() {
        val first = controllers(TemplatesController::class.java)

        assertIs<TemplatesController>(first)
        assertNotSame(first, controllers(TemplatesController::class.java))
        assertNotNull(templatesDialogs)
    }

    @Autowired
    lateinit var templatesDialogs: TemplatesDialogs

    @Autowired
    lateinit var pathsDialogs: PathsDialogs

    @Autowired
    lateinit var browser: Browser

    @Autowired
    lateinit var signInDialogs: ObjectProvider<SignInDialogs>

    /** DEC Q147, O5, O6: the sign-in dialog, its prototype controller and the system browser come from the context. */
    @Test
    fun theSignInDialogItsControllerAndTheBrowserComeFromTheContext() {
        val first = controllers(SignInController::class.java)

        assertIs<SignInController>(first)
        assertNotSame(first, controllers(SignInController::class.java))
        assertIs<SystemBrowser>(browser)
        assertNotNull(signInDialogs.ifAvailable)
    }

    @Autowired
    lateinit var settingsDialogs: ObjectProvider<SettingsDialogs>

    /** DEC Q151, P6: the settings dialog and its prototype controller come from the context. */
    @Test
    fun theSettingsDialogAndItsControllerComeFromTheContext() {
        val first = controllers(SettingsController::class.java)

        assertIs<SettingsController>(first)
        assertNotSame(first, controllers(SettingsController::class.java))
        assertNotNull(settingsDialogs.ifAvailable)
    }
}
