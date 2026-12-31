package ink.stroh.stfuok.ossecrets

/** The secure storage of the operating system cannot be used or refused a call; the message never holds a secret. */
class SecretStoreException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
