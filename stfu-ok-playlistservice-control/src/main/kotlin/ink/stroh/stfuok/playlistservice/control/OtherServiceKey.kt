package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.ossecrets.SecretStoreException

/**
 * DEC Q314 (c): the access key of another service in the OS credential store ([entries], opened when first needed),
 * never in control.properties or a log. A store that cannot be used gives its reason.
 */
class OtherServiceKey(private val entries: () -> PasswordEntries) {
    private val opened by lazy(entries)

    fun load(): Result<String?> = using { it.get(SERVICE, ACCOUNT) }

    fun save(key: String): Result<Unit> = using { it.set(SERVICE, ACCOUNT, key) }

    fun delete(): Result<Unit> = using { it.delete(SERVICE, ACCOUNT) }

    private fun <T> using(call: (PasswordEntries) -> T): Result<T> = try {
        Result.success(call(opened))
    } catch (e: SecretStoreException) {
        Result.failure(e)
    }

    companion object {
        const val SERVICE = "stfu-ok-playlistservice-control"
        const val ACCOUNT = "other-service-access-key"
    }
}
