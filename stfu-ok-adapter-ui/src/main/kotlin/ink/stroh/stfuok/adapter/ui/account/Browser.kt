package ink.stroh.stfuok.adapter.ui.account

/** Opens an address in the system browser, UI-local (DEC O5); [failed] may be called on any thread. */
fun interface Browser {
    fun open(address: String, failed: () -> Unit)
}
