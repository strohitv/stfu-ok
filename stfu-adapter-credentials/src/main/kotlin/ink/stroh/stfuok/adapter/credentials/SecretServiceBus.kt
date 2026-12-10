package ink.stroh.stfuok.adapter.credentials

import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.Struct
import org.freedesktop.dbus.Tuple
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.annotations.Position
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.messages.DBusSignal
import org.freedesktop.dbus.types.Variant

/*
 * The parts of the freedesktop Secret Service API (specification 0.2) that stfu-ok uses, as dbus-java interfaces.
 * Only the credential adapter talks to them (SecretServiceCredentialStore).
 */

/** Two out values of a D-Bus method. */
class TwoValues<A, B>(@field:Position(0) @JvmField val first: A, @field:Position(1) @JvmField val second: B) : Tuple()

/**
 * The Secret Service's secret struct (oayays): session, parameters, value, content type. dbus-java's final toString
 * shows the value, so it is never logged or printed.
 */
class SecretValue(
    @field:Position(0) @JvmField val session: DBusPath,
    @field:Position(1) @JvmField val parameters: ByteArray,
    @field:Position(2) @JvmField val value: ByteArray,
    @field:Position(3) @JvmField val contentType: String,
) : Struct()

@DBusInterfaceName("org.freedesktop.Secret.Service")
@JvmSuppressWildcards
interface SecretServiceBus : DBusInterface {
    @DBusMemberName("OpenSession")
    fun openSession(algorithm: String, input: Variant<*>): TwoValues<Variant<*>, DBusPath>

    /** Gives the unlocked, then the locked items whose attributes include all of [attributes]. */
    @DBusMemberName("SearchItems")
    fun searchItems(attributes: Map<String, String>): TwoValues<List<DBusPath>, List<DBusPath>>

    /** Gives the objects unlocked at once and a prompt ("/" when none is needed) for the rest. */
    @DBusMemberName("Unlock")
    fun unlock(objects: List<DBusPath>): TwoValues<List<DBusPath>, DBusPath>

    @DBusMemberName("GetSecrets")
    fun getSecrets(items: List<DBusPath>, session: DBusPath): Map<DBusPath, SecretValue>

    /** "/" when there is no such collection. */
    @DBusMemberName("ReadAlias")
    fun readAlias(name: String): DBusPath
}

@DBusInterfaceName("org.freedesktop.Secret.Collection")
@JvmSuppressWildcards
interface SecretCollectionBus : DBusInterface {
    /** Gives the item and a prompt ("/" when none is needed). */
    @DBusMemberName("CreateItem")
    fun createItem(properties: Map<String, Variant<*>>, secret: SecretValue, replace: Boolean): TwoValues<DBusPath, DBusPath>
}

@DBusInterfaceName("org.freedesktop.Secret.Item")
interface SecretItemBus : DBusInterface {
    /** Gives a prompt ("/" when none is needed). */
    @DBusMemberName("Delete")
    fun delete(): DBusPath
}

@DBusInterfaceName("org.freedesktop.Secret.Prompt")
interface SecretPromptBus : DBusInterface {
    @DBusMemberName("Prompt")
    fun prompt(windowId: String)

    /** The user answered the prompt; [dismissed] when they refused. */
    class Completed(path: String, @JvmField val dismissed: Boolean, @JvmField val result: Variant<*>) : DBusSignal(path, dismissed, result)
}
