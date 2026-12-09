package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ManualUploadService
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.application.TemplateSelector
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.PreparedVideos
import kotlin.test.Test
import kotlin.test.assertEquals

/** The add-videos dialog (analysis/02 U11-U14, DEC Q1, Q56-Q59). */
class ManualUploadServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val fs = InMemoryFileSystem()
    private val scripts = FakeScriptPort()
    private val letsPlay = Template(TemplateId(1), TestAccounts.A.id, name = "LP", title = "Folge <<<episode>>>", preparationScript = "prepare")
    private val shorts = Template(TemplateId(2), TestAccounts.A.id, name = "Shorts", title = "Short <<<clip>>>")
    private val templates = InMemoryTemplateRepository(letsPlay, shorts)
    private val watchPaths = InMemoryWatchPathRepository()
    private val log = RecordingLogger()
    private val service = ManualUploadService(
        watchPaths, TemplateSelector(templates, PathRules.LINUX), TemplateEvaluator(scripts, PathRules.LINUX, log),
    )

    /** analysis/02 W3, QL13: each file gets the template of its nearest directory, evaluated with its scripts. */
    @Test
    fun aPreparedFileIsEvaluatedWithTheTemplateOfItsNearestDirectory() {
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", letsPlay.id))
        watchPaths.add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos/shorts", shorts.id))

        val drafts = prepare("/videos/shorts/a.mp4").drafts

        assertEquals(listOf("/videos/shorts/a.mp4 2 Short clip!"), drafts.map { "${it.videoFile} ${it.templateId?.value} ${it.details.title}" })
    }

    /** DEC Q57, QL13: a file without a nearest directory gets the empty default template of the given account. */
    @Test
    fun aFileWithoutADirectoryGetsTheEmptyDefaultTemplate() {
        val draft = prepare("/elsewhere/a.mp4").drafts.single()

        assertEquals(TestAccounts.A.id to null, draft.accountId to draft.templateId)
    }

    private fun prepare(vararg files: String): PreparedVideos {
        files.forEach { fs.file(it) }
        return service.prepare(caller, PrepareVideos(TestAccounts.A.id, files.toList())).orFail()
    }
}
