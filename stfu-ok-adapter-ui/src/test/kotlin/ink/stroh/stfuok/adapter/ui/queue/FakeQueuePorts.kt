package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditDetails
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventSubscriber
import ink.stroh.stfuok.core.port.inbound.ExecuteQueueCommand
import ink.stroh.stfuok.core.port.inbound.MoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import ink.stroh.stfuok.core.port.inbound.RemoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Duration

/** A queue port over a map; it records every call and can refuse the next command. [inCore] tells where it runs. */
class FakeQueuePort(private val inCore: () -> Boolean = { true }) : QueuePort {
    val entries = linkedMapOf<Long, QueueEntryView>()
    val calls = mutableListOf<String>()
    val previews = mutableMapOf<Long, ByteArray>()
    var refusal: UseCaseError? = null

    fun put(vararg views: QueueEntryView) = views.forEach { entries[it.id.value] = it }

    private fun call(name: String) {
        check(inCore()) { "$name outside the core executor" }
        calls += name
    }

    override fun enqueue(caller: CallerContext, command: Enqueue): UseCaseResult<QueueEntryView> = error("not used")

    override fun list(caller: CallerContext, query: QueueQuery): UseCaseResult<Page<QueueEntryView>> {
        call("list ${query.page.offset} ${query.page.limit}")
        return UseCaseResult.Success(Page(entries.values.drop(query.page.offset).take(query.page.limit), entries.size))
    }

    override fun entry(caller: CallerContext, entryId: QueueEntryId): UseCaseResult<QueueEntryView> {
        call("entry ${entryId.value}")
        return entries[entryId.value]?.let { UseCaseResult.Success(it) }
            ?: UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_NOT_FOUND, listOf(entryId.value.toString())))
    }

    override fun thumbnail(caller: CallerContext, entryId: QueueEntryId, width: Int, height: Int): UseCaseResult<ByteArray?> {
        call("thumbnail ${entryId.value} $width $height")
        return UseCaseResult.Success(previews[entryId.value])
    }

    override fun execute(caller: CallerContext, command: ExecuteQueueCommand): UseCaseResult<QueueEntryView> {
        call("execute ${command.entryId.value} ${command.expectedVersion} ${command.command}")
        refusal?.let { refusal = null; return UseCaseResult.Failure(it) }
        return UseCaseResult.Success(entries.getValue(command.entryId.value))
    }

    override fun clear(caller: CallerContext, command: ink.stroh.stfuok.core.port.inbound.ClearQueue): UseCaseResult<Unit> {
        check(inCore()) { "clear outside the core executor" }
        calls += "clear ${command.accountId.value}"
        return UseCaseResult.Success(Unit)
    }

    override fun remove(caller: CallerContext, command: RemoveQueueEntry): UseCaseResult<Unit> {
        call("remove ${command.entryId.value} ${command.expectedVersion}")
        return UseCaseResult.Success(Unit)
    }

    /** Refuses the next editDetails when set. */
    var editRefusal: UseCaseError? = null

    override fun editDetails(caller: CallerContext, command: EditDetails): UseCaseResult<QueueEntryView> {
        call("editDetails ${command.entryId.value} ${command.expectedVersion} ${command.details.title} ${command.notifications?.mailReceiver}")
        editRefusal?.let { editRefusal = null; return UseCaseResult.Failure(it) }
        val edited = entries.getValue(command.entryId.value).let { it.copy(version = it.version + 1, details = command.details) }
        entries[command.entryId.value] = edited
        return UseCaseResult.Success(edited)
    }

    override fun move(caller: CallerContext, command: MoveQueueEntry): UseCaseResult<QueueEntryView> {
        call("move ${command.entryId.value} ${command.expectedVersion} ${command.direction}")
        refusal?.let { refusal = null; return UseCaseResult.Failure(it) }
        return UseCaseResult.Success(entries.getValue(command.entryId.value))
    }
}

/** An event port whose test publishes the events itself; it records subscribing, the interval and closing. */
class FakeEventPort(private val inCore: () -> Boolean = { true }) : EventPort {
    val subscribers = mutableListOf<EventSubscriber>()
    var interval: Duration? = null
    var closed = 0
    var subscribedBefore: (() -> Unit)? = null

    fun publish(event: Event) = subscribers.toList().forEach { it.onEvent(event) }

    override fun subscribe(caller: CallerContext, progressInterval: Duration, subscriber: EventSubscriber): UseCaseResult<Subscription> {
        check(inCore()) { "subscribe outside the core executor" }
        subscribedBefore?.invoke()
        interval = progressInterval
        subscribers += subscriber
        return UseCaseResult.Success(Subscription { subscribers -= subscriber; closed++ })
    }

    override fun snapshot(caller: CallerContext): UseCaseResult<List<Event>> = UseCaseResult.Success(emptyList())
}
