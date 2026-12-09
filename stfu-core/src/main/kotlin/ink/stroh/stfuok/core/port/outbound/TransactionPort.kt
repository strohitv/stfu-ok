package ink.stroh.stfuok.core.port.outbound

/** Outbound port (spec/11, DEC Q71): changes over several repositories that belong together. */
interface TransactionPort {
    /** Runs [block] in one transaction: all its repository changes are stored, or none. Nested calls join it. */
    fun <T> inTransaction(block: () -> T): T
}
