package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CreateTemplate
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.StartQueue
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.testkit.FakeTaskbarProgress
import org.junit.jupiter.api.io.TempDir
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * CS7b test 3 (P5): a video queued for the signed-in test channel is uploaded by the mock's timed upload (about 10 s)
 * and ends successful; the taskbar was given the progress on the way (the bar itself is checked by hand, B5).
 */
@SpringBootTest(classes = [StfuOkMockApplication::class])
@Import(MockUploadIT.RecordedTaskbar::class)
class MockUploadIT {
    @TestConfiguration(proxyBeanMethods = false)
    class RecordedTaskbar {
        @Bean
        @Primary
        fun taskbar(): FakeTaskbarProgress = FakeTaskbarProgress()
    }

    @TempDir
    lateinit var folder: Path

    @Autowired lateinit var authorization: AuthorizationPort
    @Autowired lateinit var templates: TemplatePort
    @Autowired lateinit var queue: QueuePort
    @Autowired lateinit var runs: RunControlPort
    @Autowired lateinit var taskbar: TaskbarProgressPort

    private val caller = CallerContext.LOCAL_DESKTOP
    private val channel = AccountId(InstantAuthorization.CHANNEL.id)

    private fun <T> value(result: UseCaseResult<T>): T = assertIs<UseCaseResult.Success<T>>(result, "$result").value

    private fun waitUntil(seconds: Long, condition: () -> Boolean): Boolean {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds)
        while (!condition() && System.nanoTime() < deadline) Thread.onSpinWait()
        return condition()
    }

    @Test
    fun aQueuedVideoIsUploadedByTheMockAndTheTaskbarGetsItsProgress() {
        assertTrue(waitUntil(10) { authorization.isAuthorized(channel) }, "the test channel is not signed in")
        val video = Files.write(folder.resolve("Folge 1.mp4"), ByteArray(1000))
        val template = value(templates.create(caller, CreateTemplate(channel, "Mock")))
        val entry = value(queue.enqueue(caller, Enqueue(video.toString(), template.id)))

        value(runs.startQueue(caller, StartQueue()))
        val done = waitUntil(40) { value(queue.entry(caller, entry.id)).state == JobState.SUCCESSFUL }

        assertTrue(done, "the entry is ${value(queue.entry(caller, entry.id)).state}")
        assertTrue((taskbar as FakeTaskbarProgress).calls.isNotEmpty(), "the taskbar got nothing")
    }
}
