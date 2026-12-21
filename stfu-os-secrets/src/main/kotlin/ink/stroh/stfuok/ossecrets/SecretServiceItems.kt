package ink.stroh.stfuok.ossecrets

import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.types.Variant
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * The OS store on Linux: the freedesktop Secret Service (GNOME Keyring, KWallet's ksecretd, KeePassXC) on the
 * session bus, through dbus-java 5 (DEC Q88). A "plain" session: the secret crosses only the user's own bus. Items
 * are found by their attributes; new items go to the default collection. Locked items are unlocked through the
 * service's prompt; a dismissed prompt fails the call (DEC Q91).
 */
class SecretServiceItems private constructor(
    private val connection: DBusConnection,
    private val promptTimeout: Duration,
) : AutoCloseable {

    private val secrets = remote<SecretServiceBus>(SERVICE_PATH)
    private val session: DBusPath = secrets.openSession("plain", Variant("")).second

    /** Creates the item, or replaces the one with the same [attributes]. */
    @Synchronized
    fun save(label: String, attributes: Map<String, String>, secret: String) = calling {
        val collection = secrets.readAlias("default")
        if (collection.path == NO_OBJECT) throw SecretStoreException("The Secret Service has no default collection")
        unlock(listOf(collection))
        val properties = mapOf<String, Variant<*>>(
            "org.freedesktop.Secret.Item.Label" to Variant(label),
            "org.freedesktop.Secret.Item.Attributes" to Variant(attributes, "a{ss}"),
        )
        val value = SecretValue(session, ByteArray(0), secret.toByteArray(Charsets.UTF_8), "text/plain; charset=utf8")
        val created = remote<SecretCollectionBus>(collection.path).createItem(properties, value, true)
        awaitPrompt(created.second)
        Unit
    }

    /** The secret of the first item that has all [attributes], or null. */
    @Synchronized
    fun load(attributes: Map<String, String>): String? = calling {
        val item = find(attributes).firstOrNull() ?: return@calling null
        secrets.getSecrets(listOf(item), session)[item]?.value?.toString(Charsets.UTF_8)
    }

    /** Deletes every item that has all [attributes]. */
    @Synchronized
    fun delete(attributes: Map<String, String>) = calling { find(attributes).forEach(::deleteItem) }

    override fun close() = connection.disconnect()

    /** Searches without unlocking, so no prompt comes up (DEC Q91). */
    private fun probe(attributes: Map<String, String>) {
        secrets.searchItems(attributes)
    }

    /** Unlocks the locked matches, which may ask the user. */
    private fun find(attributes: Map<String, String>): List<DBusPath> {
        val found = secrets.searchItems(attributes)
        return if (found.second.isEmpty()) found.first else found.first + unlock(found.second)
    }

    private fun unlock(objects: List<DBusPath>): List<DBusPath> {
        val unlocked = secrets.unlock(objects)
        if (unlocked.second.path == NO_OBJECT) return unlocked.first
        @Suppress("UNCHECKED_CAST")
        return unlocked.first + (awaitPrompt(unlocked.second)?.value as? List<DBusPath>).orEmpty()
    }

    private fun deleteItem(item: DBusPath) {
        awaitPrompt(remote<SecretItemBus>(item.path).delete())
    }

    /** Shows the prompt and waits for the user's answer; "/" means no prompt is needed. */
    private fun awaitPrompt(prompt: DBusPath): Variant<*>? {
        if (prompt.path == NO_OBJECT) return null
        val promptObject = remote<SecretPromptBus>(prompt.path)
        val answer = CompletableFuture<SecretPromptBus.Completed>()
        connection.addSigHandler(SecretPromptBus.Completed::class.java, promptObject) { answer.complete(it) }.use {
            promptObject.prompt("")
            val completed = try {
                answer.get(promptTimeout.toMillis(), TimeUnit.MILLISECONDS)
            } catch (_: TimeoutException) {
                throw SecretStoreException("No answer to the Secret Service prompt within $promptTimeout")
            }
            if (completed.dismissed) throw SecretStoreException("The Secret Service prompt was dismissed")
            return completed.result
        }
    }

    private inline fun <reified T : DBusInterface> remote(path: String): T =
        connection.getRemoteObject(BUS_NAME, path, T::class.java, true)

    companion object {
        private const val BUS_NAME = "org.freedesktop.secrets"
        private const val SERVICE_PATH = "/org/freedesktop/secrets"
        private const val NO_OBJECT = "/"

        /** How long a prompt (unlocking, deleting) may wait for the user. */
        val PROMPT_TIMEOUT: Duration = Duration.ofMinutes(2)

        /** Connects and searches for [probe] (no write, no prompt, DEC Q91); throws SecretStoreException when unavailable. */
        fun open(probe: Map<String, String>): SecretServiceItems {
            val connection = try {
                DBusConnectionBuilder.forSessionBus().withShared(false).build()
            } catch (failure: Exception) {
                throw SecretStoreException("The D-Bus session bus is unavailable: ${failure.message}", failure)
            }
            try {
                return SecretServiceItems(connection, PROMPT_TIMEOUT).also { it.probe(probe) }
            } catch (failure: Exception) {
                connection.disconnect()
                throw SecretStoreException("The Secret Service is unavailable: ${failure.message}", failure)
            }
        }

        /** Every failure of a call becomes a SecretStoreException; its message never holds a secret. */
        private inline fun <T> calling(call: () -> T): T = try {
            call()
        } catch (failure: SecretStoreException) {
            throw failure
        } catch (failure: Exception) {
            throw SecretStoreException("The Secret Service call failed: ${failure.message}", failure)
        }
    }
}
