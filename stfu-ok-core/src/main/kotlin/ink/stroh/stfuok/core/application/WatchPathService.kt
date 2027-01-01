package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveWatchPath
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
        refusal(command.accountId, command.directory, command.templateId, except = null)?.let { return it }
        val added = repository.add(WatchPath.newWithDefaults(command.accountId, command.directory, command.templateId))
        announce(EventType.WATCH_PATH_ADDED, added)
        return UseCaseResult.Success(added.toView())
    }

    override fun update(caller: CallerContext, command: UpdateWatchPath): UseCaseResult<WatchPathView> {
        val stored = repository.find(command.id) ?: return failure(ErrorCode.WATCH_PATH_NOT_FOUND, command.id.value)
        refusal(stored.accountId, command.directory, command.templateId, except = stored.id)?.let { return it }
        if (command.moveAfterUpload && command.moveTarget?.let(rules::isAbsolute) != true) return failure(ErrorCode.MOVE_TARGET_MISSING)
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

    override fun remove(caller: CallerContext, id: WatchPathId): UseCaseResult<Unit> {
        val stored = repository.find(id)?.takeIf { repository.remove(id) } ?: return failure(ErrorCode.WATCH_PATH_NOT_FOUND, id.value)
        announce(EventType.WATCH_PATH_REMOVED, stored)
        return UseCaseResult.Success(Unit)
    }

    override fun removeAll(caller: CallerContext, accountId: AccountId): UseCaseResult<Int> {
        val removed = repository.removeAll(accountId)
        removed.forEach { announce(EventType.WATCH_PATH_REMOVED, it) }
        return UseCaseResult.Success(removed.size)
    }

    override fun move(caller: CallerContext, command: MoveWatchPath): UseCaseResult<Unit> {
        val moved = repository.find(command.id) ?: return failure(ErrorCode.WATCH_PATH_NOT_FOUND, command.id.value)
        val order = repository.findByAccount(moved.accountId)
        val up = command.direction == MoveDirection.UP
        val neighbour = order.getOrNull(order.indexOfFirst { it.id == moved.id } + if (up) -1 else 1)
            ?: return failure(if (up) ErrorCode.WATCH_PATH_AT_START else ErrorCode.WATCH_PATH_AT_END)
        repository.swapOrder(moved.id, neighbour.id)
        announce(EventType.WATCH_PATH_CHANGED, moved)
        announce(EventType.WATCH_PATH_CHANGED, neighbour)
        return UseCaseResult.Success(Unit)
    }

    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<WatchPathView>> =
        UseCaseResult.Success(repository.findByAccount(accountId).map { it.toView() })

    /** Why a directory with this template cannot be stored for the account (DEC Q156), or null; [except] is the entry being changed. */
    private fun refusal(accountId: AccountId, directory: String, templateId: TemplateId, except: WatchPathId?): UseCaseResult.Failure? = when {
        !rules.isAbsolute(directory) -> failure(ErrorCode.WATCH_PATH_INVALID)
        repository.findByAccount(accountId).any { it.id != except && rules.sameName(it.directory, directory) } ->
            failure(ErrorCode.WATCH_PATH_DUPLICATE, directory)
        !isTemplateOf(accountId, templateId) -> failure(ErrorCode.TEMPLATE_NOT_FOUND, templateId.value)
        else -> null
    }

    /** The account's own template or the empty default template (DEC Q156, Q164). */
    private fun isTemplateOf(accountId: AccountId, id: TemplateId) =
        id == Template.EMPTY_ID || templates.find(id)?.accountId == accountId

    private fun announce(type: EventType, path: WatchPath) =
        events.publish(type, "watchPath:${path.id.value}", path.accountId, mapOf("directory" to path.directory))

    private fun WatchPath.toView() = WatchPathView(
        id, accountId, directory, templateId, filterPatterns, recursive, includeHidden, inactive, searchOrder, moveAfterUpload, moveTarget,
        lastDetected?.path, lastDetected?.at,
    )
}
