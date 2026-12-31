package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals

@SpringBootTest(args = ["showreleasenotes", "--x=1"])
@Import(FakeOutboundAdapters::class)
class StartupIT {

    @Autowired
    lateinit var runMode: ObjectProvider<RunMode>

    @Autowired
    lateinit var arguments: ApplicationArguments

    @Test
    fun applicationContextExposesTheArgumentsAndTheDesktopRunMode() {
        assertEquals(listOf("showreleasenotes", "--x=1"), arguments.sourceArgs.toList())
        assertEquals(RunMode.DESKTOP, runMode.ifAvailable)
    }
}
