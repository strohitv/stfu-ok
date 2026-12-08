package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.WatchPathPort

/**
 * Test-only headless inbound adapter: drives the use cases through the
 * inbound ports, with plain input like a command line would give it, and
 * without any UI (spec/09 rule 14). Following events comes with the event
 * port in C2 (DEC Q21).
 */
class HeadlessTestClient(private val watchPaths: WatchPathPort, private val caller: CallerContext) {

    fun addWatchDirectory(account: String, directory: String, templateId: Long) {
        watchPaths.add(caller, AddWatchPath(AccountId(account), directory, TemplateId(templateId))).orFail()
    }

    fun watchDirectories(account: String): List<String> = watchPaths.list(caller, AccountId(account)).orFail().map { it.directory }
}
