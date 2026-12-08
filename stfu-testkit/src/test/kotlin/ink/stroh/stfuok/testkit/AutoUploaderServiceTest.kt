package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import kotlin.test.Test
import kotlin.test.assertEquals

class AutoUploaderServiceTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val events = EventBus(MutableClock())
    private val gaming = Template(TemplateId(1), TestAccounts.A.id, name = "Gaming")
    private val series = Template(TemplateId(2), TestAccounts.B.id, name = "Series")
    private val service = AutoUploaderService(fs, queue, archive, InMemoryTemplateRepository(gaming, series), events, PathRules.LINUX)

    @Test
    fun theInitialScanQueuesTheFoundFilesWithTheClosestTemplateAndItsAccount() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.directory("/videos/series")
        fs.file("/videos/series/s1.mp4")
        val videos = directory(1, "/videos", gaming.id, recursive = true)
        val seriesDirectory = directory(2, "/videos/series", series.id)

        val result = service.initialScan(AutoUploaderRun(listOf(videos, seriesDirectory)))

        assertEquals(
            listOf("/videos/a.mp4 1 account-a", "/videos/series/s1.mp4 2 account-b"),
            queued().map { "${it.videoFile} ${it.templateId?.value} ${it.accountId.value}" },
        )
        assertEquals(2, result.queued)
    }

    @Test
    fun inactiveDirectoriesAreNotScanned() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")

        service.initialScan(AutoUploaderRun(listOf(directory(1, "/videos", gaming.id).copy(inactive = true))))

        assertEquals(emptyList(), queued())
    }

    private fun queued() = queue.query(QueueFilter(), PageRequest(0, 100)).items

    private fun directory(id: Long, path: String, templateId: TemplateId, recursive: Boolean = false) =
        WatchPath.newWithDefaults(TestAccounts.A.id, path, templateId).copy(id = WatchPathId(id), recursive = recursive)
}
