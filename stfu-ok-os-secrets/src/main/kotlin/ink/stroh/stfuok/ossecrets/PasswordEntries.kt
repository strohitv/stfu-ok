package ink.stroh.stfuok.ossecrets

/** Password entries of an OS store, by service and account name; a missing entry reads as null. */
interface PasswordEntries {
    fun get(service: String, account: String): String?

    fun set(service: String, account: String, password: String)

    /** Nothing happens when there is no such entry. */
    fun delete(service: String, account: String)
}
