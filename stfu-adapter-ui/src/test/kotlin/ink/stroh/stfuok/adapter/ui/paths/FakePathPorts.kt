package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.MarkAllAsUploaded
import ink.stroh.stfuok.core.port.inbound.MoveWatchPath
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UpdateWatchPath
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.WatchPathView

/**
 * The watch path and AutoUploader ports of the paths views in one fake (DEC Q155-Q159): records every call with its
 * argument, answers from [paths] and [modes]; [refusal] makes every changing call fail; [inCore] tells where it runs.
 */
class FakePathPorts(private val inCore: () -> Boolean = { true }) : WatchPathPort, AutoUploaderPort {
    val paths = mutableListOf<WatchPathView>()
    var modes = mapOf<WatchPathId, DirectoryMode>()
    var refusal: UseCaseError? = null
    val calls = mutableListOf<String>()

    private fun call(name: String) {
        check(inCore()) { "$name outside the core executor" }
        calls += name
    }

    private fun <T> changing(name: String, change: () -> T): UseCaseResult<T> {
        call(name)
        return refusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(change())
    }

    override fun add(caller: CallerContext, command: AddWatchPath) = changing("add ${command.directory} ${command.templateId.value}") {
        view(WatchPathId((paths.maxOfOrNull { it.id.value } ?: 0) + 1), command.directory, command.accountId, command.templateId).also { paths += it }
    }

    override fun update(caller: CallerContext, command: UpdateWatchPath) = changing("update $command") {
        val old = paths.first { it.id == command.id }
        old.copy(
            directory = command.directory, templateId = command.templateId, filterPatterns = command.filterPatterns,
            recursive = command.recursive, includeHidden = command.includeHidden, inactive = command.inactive,
            searchOrder = command.searchOrder, moveAfterUpload = command.moveAfterUpload, moveTarget = command.moveTarget,
        ).also { paths[paths.indexOf(old)] = it }
    }

    override fun remove(caller: CallerContext, id: WatchPathId) = changing("remove ${id.value}") { paths.removeIf { it.id == id }; Unit }

    override fun removeAll(caller: CallerContext, accountId: AccountId) = changing("removeAll ${accountId.value}") {
        paths.count { it.accountId == accountId }.also { paths.removeIf { it.accountId == accountId } }
    }

    override fun move(caller: CallerContext, command: MoveWatchPath) = changing("move ${command.id.value} ${command.direction}") {
        val index = paths.indexOfFirst { it.id == command.id }
        val other = index + if (command.direction.name == "UP") -1 else 1
        paths[index] = paths[other].also { paths[other] = paths[index] }
    }

    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<WatchPathView>> {
        call("list ${accountId.value}")
        return UseCaseResult.Success(paths.filter { it.accountId == accountId })
    }

    override fun markAllAsUploaded(caller: CallerContext, command: MarkAllAsUploaded) =
        changing("markAllAsUploaded ${command.watchPathId.value}") { emptyList<ArchiveEntryView>() }

    override fun directoryModes(caller: CallerContext): UseCaseResult<Map<WatchPathId, DirectoryMode>> {
        call("directoryModes")
        return UseCaseResult.Success(modes)
    }

    companion object {
        fun view(id: WatchPathId, directory: String, accountId: AccountId = AccountId("UC1"), templateId: TemplateId = TemplateId(0)) =
            WatchPathView(id, accountId, directory, templateId, "*.mp4;*.mkv", false, false, false, SearchOrder.NAME_ASCENDING, false)
    }
}

/** The template list (DEC Q160); it records its calls into [calls], shared with [FakePathPorts]. */
class FakeTemplatePort(private val calls: MutableList<String>, private val inCore: () -> Boolean = { true }) : TemplatePort {
    var templates = listOf<TemplateSummary>()

    /** Templates in the recycle bin, read one by one (DEC Q176, Q178). */
    var binned = listOf<ink.stroh.stfuok.core.domain.Template>()

    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<TemplateSummary>> {
        check(inCore()) { "templates outside the core executor" }
        calls += "templates ${accountId.value}"
        return UseCaseResult.Success(templates)
    }

    override fun template(caller: CallerContext, id: TemplateId): UseCaseResult<ink.stroh.stfuok.core.domain.Template> {
        check(inCore()) { "template outside the core executor" }
        calls += "template ${id.value}"
        return binned.firstOrNull { it.id == id }?.let { UseCaseResult.Success(it) }
            ?: UseCaseResult.Failure(UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.TEMPLATE_NOT_FOUND, listOf("${id.value}")))
    }
    override fun create(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.CreateTemplate) = error("not used by the paths views")
    override fun update(caller: CallerContext, template: ink.stroh.stfuok.core.domain.Template) = error("not used by the paths views")
    override fun updateScripts(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.UpdateTemplateScripts) = error("not used by the paths views")
    override fun setNextUploadSuggestion(caller: CallerContext, id: TemplateId, suggestion: java.time.LocalDateTime?) =
        error("not used by the paths views")
    override fun duplicate(caller: CallerContext, id: TemplateId) = error("not used by the paths views")
    override fun move(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.MoveTemplate) = error("not used by the paths views")
    override fun remove(caller: CallerContext, id: TemplateId) = error("not used by the paths views")
    override fun removeAll(caller: CallerContext, accountId: AccountId) = error("not used by the paths views")
}

/** A paths tab controller on fakes without a channel, for tests that load views including the tab. */
fun fakePathsController(messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages, now: java.util.concurrent.Executor): PathsController {
    val ports = FakePathPorts()
    return PathsController(
        PathListModel(
            ink.stroh.stfuok.adapter.ui.account.FakeAccountPort(), ports, FakeTemplatePort(ports.calls), ports,
            ink.stroh.stfuok.adapter.ui.queue.FakeEventPort(), WatchPathPresenter(messages, java.time.ZoneOffset.UTC), now, now,
        ),
    )
}

/** The run state for the run notice of the paths dialog (DEC Q158); every other operation is not used there. */
class FakeRunControlPort(private val inCore: () -> Boolean = { true }) : ink.stroh.stfuok.core.port.inbound.RunControlPort {
    var state = ink.stroh.stfuok.core.domain.RunState.STOPPED

    override fun status(caller: CallerContext) =
        UseCaseResult.Success(ink.stroh.stfuok.core.domain.RunStatus(state)).also { check(inCore()) { "status outside the core executor" } }

    override fun startAutoUploader(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.StartAutoUploader) = error("unused")
    override fun startQueue(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.StartQueue) = error("unused")
    override fun stop(caller: CallerContext) = error("unused")
    override fun finishThenStop(caller: CallerContext) = error("unused")
    override fun stopAutoUploader(caller: CallerContext) = error("unused")
    override fun stopQueue(caller: CallerContext) = error("unused")
    override fun cancelEndAction(caller: CallerContext) = error("unused")
    override fun changeEndAction(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.ChangeEndAction) = error("unused")
    override fun programs(caller: CallerContext) = error("unused")
    /** What startTimes gives (DEC Q47g). */
    var startTimeRows: UseCaseResult<List<ink.stroh.stfuok.core.port.inbound.DirectoryStartTimes>> = UseCaseResult.Success(emptyList())

    override fun startTimes(caller: CallerContext) = startTimeRows.also { check(inCore()) { "startTimes outside the core executor" } }
}
