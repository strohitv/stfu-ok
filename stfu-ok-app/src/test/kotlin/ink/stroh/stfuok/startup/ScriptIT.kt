package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import java.nio.file.Path
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/04 Scripting, DEC Q83: the running app evaluates template code blocks with the Kotlin script adapter. */
class ScriptIT {

    @TempDir
    lateinit var directory: Path

    @Test
    fun aTemplateCodeBlockIsRunByTheKotlinScriptAdapter() {
        val template = Template(TemplateId(1), TestAccounts.A.id, name = "Let's Play", title = "<<<filename.uppercase()>>> (<<<template>>>)")

        val title = SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            // DEC D2: a ceiling only, so a slow compile on a busy machine cannot turn the title into a timeout.
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}", "--stfuok.scripts.timeout=PT5M")
            .use { context -> context.getBean(TemplateEvaluator::class.java).evaluate(template, "/videos/folge 1.mp4").details.title }

        assertEquals("FOLGE 1 (Let's Play)", title)
    }

    /** DEC Q84: 10 s unless configured. */
    @Test
    fun theScriptTimeoutIsTenSecondsByDefault() {
        val timeout = SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}")
            .use { context -> context.environment.getProperty("stfuok.scripts.timeout", Duration::class.java) }

        assertEquals(Duration.ofSeconds(10), timeout)
    }
}
