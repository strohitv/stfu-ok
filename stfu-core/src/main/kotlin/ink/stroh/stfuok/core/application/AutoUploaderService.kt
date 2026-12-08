package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.ScanResult
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

/** The AutoUploader use cases: scanning watched directories and queueing new videos (spec/07, analysis/05). */
class AutoUploaderService(
    private val fs: FileSystemPort,
    private val queue: QueueRepository,
    private val archive: ArchiveRepository,
    templates: TemplateRepository,
    private val events: EventPublisher,
    private val rules: PathRules,
) {
    private val scanner = DirectoryScanner(fs, rules)
    private val selector = TemplateSelector(templates, rules)

    /** Scans every directory of the run when the upload routine starts (spec/07, analysis/05 1.1). */
    fun initialScan(run: AutoUploaderRun): ScanResult {
        var found = 0
        var queued = 0
        val watched = run.directories.filter { !it.inactive && it.id !in run.ignoredThisTime }
        for (directory in watched) {
            for (file in scanner.scan(directory)) {
                found++
                if (queue.findByVideoFile(file.path) != null) continue
                val template = selector.select(file.path, watched, directory.accountId)
                queue.add(QueueEntry.forTemplate(template, file.path))
                queued++
            }
        }
        return ScanResult(found, queued)
    }
}
