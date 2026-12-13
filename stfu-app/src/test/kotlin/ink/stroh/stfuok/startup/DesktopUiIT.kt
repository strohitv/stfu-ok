package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.wiring.SpringControllers
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotSame

/** The desktop UI wiring (spec/04, DEC Q134-Q137); the window stays closed in tests (stfu.ui.enabled=false). */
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

    @Test
    fun theUiSpeaksGerman() {
        assertEquals("de", messages.locale.language)
        assertEquals("Strohis Toolset For Uploads - On Kotlin", messages.text("main.title"))
    }
}
