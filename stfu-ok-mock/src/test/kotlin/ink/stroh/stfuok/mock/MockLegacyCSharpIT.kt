package ink.stroh.stfuok.mock

import ink.stroh.stfuok.adapter.legacycsharp.HostFixture
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CreateTemplate
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.UpdateTemplateScripts
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * CS7b test 7 (P6): the mock's Legacy C# Support pointed at a folder laid out like an old installation, with Roslyn
 * 1.3.2 from NuGet (HostFixture, CS4); a template with Legacy C# Support gives its C# block's result in the queued
 * video's title. Windows only: the host is built with the .NET Framework's csc.exe.
 */
@EnabledOnOs(OS.WINDOWS)
@SpringBootTest(classes = [StfuOkMockApplication::class])
class MockLegacyCSharpIT {
    @TempDir
    lateinit var folder: Path

    @Autowired lateinit var legacyCSharp: LegacyCSharpSupportPort
    @Autowired lateinit var templates: TemplatePort
    @Autowired lateinit var queue: QueuePort

    private val caller = CallerContext.LOCAL_DESKTOP
    private val channel = AccountId(InstantAuthorization.CHANNEL.id)

    private fun <T> value(result: UseCaseResult<T>): T = assertIs<UseCaseResult.Success<T>>(result, "$result").value

    @Test
    fun aCSharpTemplateGivesItsBlocksResultInTheTitle() {
        val installation = HostFixture.installation(Files.createDirectories(folder.resolve("stfu")))
        value(legacyCSharp.saveFolder(caller, installation.toString()))
        val created = value(templates.create(caller, CreateTemplate(channel, "C#")))
        value(templates.update(caller, created.copy(title = "<<<filename.ToUpper()>>>")))
        value(templates.updateScripts(caller, UpdateTemplateScripts(created.id, "", "", "", legacyCSharp = true)))
        val video = Files.write(folder.resolve("Folge 1.mp4"), ByteArray(1000))

        val entry = value(queue.enqueue(caller, Enqueue(video.toString(), created.id)))

        assertEquals("FOLGE 1", value(queue.entry(caller, entry.id)).details.title, "${value(legacyCSharp.requirements(caller))}")
    }

    /** Before the temp folder is deleted: a running host keeps the installation's DLLs open on Windows. */
    @AfterEach
    fun endHosts() = HostFixture.endLeftoverHosts()
}
