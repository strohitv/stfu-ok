package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.ossecrets.SecretStoreException

/** A failure of the shared OS store (PS3 P3) reaches the core as its own CredentialStoreException, same message. */
internal inline fun <T> asCredentialStoreError(call: () -> T): T = try {
    call()
} catch (failure: SecretStoreException) {
    throw CredentialStoreException(failure.message.orEmpty(), failure)
}
