package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.port.outbound.QueueRepository

/** In-memory fake of [QueueRepository]. */
class InMemoryQueueRepository : QueueRepository {
    private val entries = mutableListOf<QueueEntry>()
    private var lastId = 0L

    override fun add(entry: QueueEntry): QueueEntry {
        val stored = entry.copy(id = QueueEntryId(++lastId), version = 1, position = (entries.maxOfOrNull { it.position } ?: 0) + 1)
        entries += stored
        return stored
    }

    override fun find(id: QueueEntryId): QueueEntry? = entries.find { it.id == id }

    override fun update(changed: QueueEntry): QueueEntry? {
        val index = entries.indexOfFirst { it.id == changed.id }
        if (index < 0 || entries[index].version != changed.version) return null
        val stored = changed.copy(version = changed.version + 1, position = entries[index].position)
        entries[index] = stored
        return stored
    }

    override fun saveResumeData(id: QueueEntryId, resumeData: ResumeData?) {
        val index = entries.indexOfFirst { it.id == id }
        if (index >= 0) entries[index] = entries[index].copy(resumeData = resumeData)
    }

    override fun remove(id: QueueEntryId) {
        entries.removeIf { it.id == id }
    }

    override fun neighbour(id: QueueEntryId, up: Boolean): QueueEntry? {
        val ordered = entries.sortedBy { it.position }
        val index = ordered.indexOfFirst { it.id == id }
        if (index < 0) return null
        return ordered.getOrNull(if (up) index - 1 else index + 1)
    }

    override fun swapOrder(first: QueueEntry, second: QueueEntry): Pair<QueueEntry, QueueEntry>? {
        val firstIndex = entries.indexOfFirst { it.id == first.id }
        val secondIndex = entries.indexOfFirst { it.id == second.id }
        if (entries.getOrNull(firstIndex)?.version != first.version || entries.getOrNull(secondIndex)?.version != second.version) return null
        val swapped = first.copy(version = first.version + 1, position = second.position) to
            second.copy(version = second.version + 1, position = first.position)
        entries[firstIndex] = swapped.first
        entries[secondIndex] = swapped.second
        return swapped
    }

    override fun findByVideoFile(videoFile: String): QueueEntry? = entries.find { it.videoFile == videoFile }

    override fun query(filter: QueueFilter, page: PageRequest): Page<QueueEntry> {
        val matching = entries
            .sortedBy { it.position }
            .filter { filter.accountId == null || it.accountId == filter.accountId }
            .filter { filter.states.isEmpty() || it.state in filter.states }
        return Page(matching.drop(page.offset).take(page.limit), matching.size)
    }

    override fun findVideoFiles(videoFiles: Collection<String>, caseSensitive: Boolean): Set<String> =
        videoFiles.filter { candidate -> entries.any { it.videoFile.equals(candidate, ignoreCase = !caseSensitive) } }.toSet()
}
