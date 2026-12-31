package ink.stroh.stfuok.ossecrets

/**
 * Password entries in the Secret Service (Linux) by service and account name: the item attributes "service" and
 * "account", labelled "<service> <account>".
 */
class SecretServiceEntries(private val items: SecretServiceItems) : PasswordEntries, AutoCloseable {

    override fun get(service: String, account: String): String? = items.load(attributes(service, account))

    override fun set(service: String, account: String, password: String) =
        items.save("$service $account", attributes(service, account), password)

    override fun delete(service: String, account: String) = items.delete(attributes(service, account))

    override fun close() = items.close()

    private fun attributes(service: String, account: String) = mapOf("service" to service, "account" to account)

    companion object {
        /** Connects and searches for [service]'s items (no write, no prompt, DEC Q91). */
        fun open(service: String): SecretServiceEntries = SecretServiceEntries(SecretServiceItems.open(mapOf("service" to service)))
    }
}
