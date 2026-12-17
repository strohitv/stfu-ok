package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveWatchPath
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Test-only headless inbound adapter: drives the use cases through the
 * inbound ports, with plain input like a command line would give it, and
 * without any UI (spec/09 rule 14), and follows the events through the
 * event port (DEC Q21).
 */
class HeadlessTestClient(private val watchPaths: WatchPathPort, events: EventPort, private val caller: CallerContext) {

    private val received = CopyOnWriteArrayList<Event>()

    init {
        events.subscribe(caller) { received += it }.orFail()
    }

    /** The events received since this client was created. */
    val receivedEvents: List<Event> get() = received.toList()


    fun addWatchDirectory(account: String, directory: String, templateId: Long) {
        watchPaths.add(caller, AddWatchPath(AccountId(account), directory, TemplateId(templateId))).orFail()
    }

    fun watchDirectories(account: String): List<String> = watchPaths.list(caller, AccountId(account)).orFail().map { it.directory }

    fun moveWatchDirectoryUp(account: String, directory: String) {
        watchPaths.move(caller, MoveWatchPath(idOf(account, directory), MoveDirection.UP)).orFail()
    }

    fun removeWatchDirectory(account: String, directory: String) {
        watchPaths.remove(caller, idOf(account, directory)).orFail()
    }

    private fun idOf(account: String, directory: String) =
        watchPaths.list(caller, AccountId(account)).orFail().single { it.directory == directory }.id
}
