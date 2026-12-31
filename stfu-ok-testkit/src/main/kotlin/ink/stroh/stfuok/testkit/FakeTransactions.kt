package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.TransactionPort

/** Runs the block directly; [atEnd] runs at the end of each transaction, to look at the state it leaves. */
class FakeTransactions : TransactionPort {
    var count = 0
        private set
    var atEnd: () -> Unit = {}

    override fun <T> inTransaction(block: () -> T): T {
        count++
        return block().also { atEnd() }
    }
}
