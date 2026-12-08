package ink.stroh.stfuok.startup

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.assertEquals

@SpringBootTest(args = ["showreleasenotes", "--x=1"])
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
