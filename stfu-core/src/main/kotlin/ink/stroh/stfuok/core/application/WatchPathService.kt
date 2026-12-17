package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.UpdateWatchPath
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

class WatchPathService(
    private val repository: WatchPathRepository,
    private val events: EventPublisher,
    private val rules: PathRules,
    private val templates: TemplateRepository,
) : WatchPathPort {

    override fun add(caller: CallerContext, command: AddWatchPath): UseCaseResult<WatchPathView> {
        if (!rules.isAbsolute(command.directory)) return failure(ErrorCode.WATCH_PATH_INVALID)
        if (repository.findByAccount(command.accountId).any { rules.sameName(it.directory, command.directory) }) {
            return failure(ErrorCode.WATCH_PATH_DUPLICATE, command.directory)
        }
        if (!isTemplateOf(command.accountId, command.templateId)) return failure(ErrorCode.TEMPLATE_NOT_FOUND, command.templateId.value)
        val added = repository.add(WatchPath.newWithDefaults(command.accountId, command.directory, command.templateId))
        announce(EventType.WATCH_PATH_ADDED, added)
        return UseCaseResult.Success(added.toView())
    }

    override fun update(caller: CallerContext, command: UpdateWatchPath): UseCaseResult<WatchPathView> {
        val stored = repository.find(command.id) ?: return failure(ErrorCode.WATCH_PATH_NOT_FOUND, command.id.value)
        val changed = stored.copy(
            directory = command.directory,
            templateId = command.templateId,
            filterPatterns = command.filterPatterns,
            inactive = command.inactive,
            searchOrder = command.searchOrder,
            moveAfterUpload = command.moveAfterUpload,
            moveTarget = command.moveTarget,
        ).withRecursive(command.recursive).withIncludeHidden(command.includeHidden) // DEC T3: recursive first
        val updated = repository.update(changed) ?: return failure(ErrorCode.WATCH_PATH_NOT_FOUND, command.id.value)
        announce(EventType.WATCH_PATH_CHANGED, updated)
        return UseCaseResult.Success(updated.toView())
    }

    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<WatchPathView>> =
        UseCaseResult.Success(repository.findByAccount(accountId).map { it.toView() })

    /** The account's own template or the empty default template (DEC Q156, Q164). */
    private fun isTemplateOf(accountId: AccountId, id: TemplateId) =
        id == Template.EMPTY_ID || templates.find(id)?.accountId == accountId

    private fun announce(type: EventType, path: WatchPath) =
        events.publish(type, "watchPath:${path.id.value}", path.accountId, mapOf("directory" to path.directory))

    private fun WatchPath.toView() = WatchPathView(
        id, accountId, directory, templateId, filterPatterns, recursive, includeHidden, inactive, searchOrder, moveAfterUpload, moveTarget,
    )
}
