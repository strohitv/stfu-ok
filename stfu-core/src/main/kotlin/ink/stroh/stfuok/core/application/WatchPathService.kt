package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

class WatchPathService(
    private val repository: WatchPathRepository,
    private val events: EventPublisher,
    private val rules: PathRules,
) : WatchPathPort {

    override fun add(caller: CallerContext, command: AddWatchPath): UseCaseResult<WatchPathView> {
        if (!rules.isAbsolute(command.directory)) return failure(ErrorCode.WATCH_PATH_INVALID)
        if (repository.findByAccount(command.accountId).any { rules.sameName(it.directory, command.directory) }) {
            return failure(ErrorCode.WATCH_PATH_DUPLICATE, command.directory)
        }
        val added = repository.add(WatchPath.newWithDefaults(command.accountId, command.directory, command.templateId))
        events.publish(EventType.WATCH_PATH_ADDED, "watchPath:${added.id.value}", added.accountId, mapOf("directory" to added.directory))
        return UseCaseResult.Success(added.toView())
    }

    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<WatchPathView>> =
        UseCaseResult.Success(repository.findByAccount(accountId).map { it.toView() })

    private fun WatchPath.toView() = WatchPathView(
        id, accountId, directory, templateId, filterPatterns, recursive, includeHidden, inactive, searchOrder, moveAfterUpload,
    )
}
