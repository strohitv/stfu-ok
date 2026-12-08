package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

class WatchPathService(private val repository: WatchPathRepository) : WatchPathPort {

    override fun add(command: AddWatchPath): WatchPathView =
        repository.add(
            WatchPath(
                id = WatchPathId(0),
                accountId = command.accountId,
                directory = command.directory,
                templateId = command.templateId,
                filterPatterns = "*.mp4;*.mkv",
                recursive = false,
                includeHidden = false,
                inactive = false,
                searchOrder = SearchOrder.NAME_ASCENDING,
                moveAfterUpload = false,
            ),
        ).toView()

    override fun list(accountId: AccountId): List<WatchPathView> =
        repository.findByAccount(accountId).map { it.toView() }

    private fun WatchPath.toView() = WatchPathView(
        id, accountId, directory, templateId, filterPatterns, recursive, includeHidden, inactive, searchOrder, moveAfterUpload,
    )
}
