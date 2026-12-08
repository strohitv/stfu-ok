package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.ScanResult
import ink.stroh.stfuok.core.port.inbound.EventType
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
            val files = scanner.scan(directory)
            found += files.size
            val known = knownVideoFiles(files.map { it.path })
            for (file in files) {
                if (file.path in known) continue
                val template = selector.select(file.path, watched, directory.accountId)
                val added = queue.add(QueueEntry.forTemplate(template, file.path))
                events.publishQueueEntry(EventType.QUEUE_ENTRY_ADDED, added)
                queued++
            }
        }
        return ScanResult(found, queued)
    }

    /** Paths already in the queue or the archive (QL12), one lookup each (DEC Q29i), with the OS case rule (DEC Q26). */
    private fun knownVideoFiles(paths: List<String>): Set<String> =
        queue.findVideoFiles(paths, rules.caseSensitive) + archive.findVideoFiles(paths, rules.caseSensitive)
}
