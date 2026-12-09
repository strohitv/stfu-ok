package ink.stroh.stfuok.adapter.persistence

import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/** Why the database could not be opened at startup (spec/11 "clear error messages", DEC Q76); [key] is its text. */
enum class DatabaseProblem(val key: String) {
    UNKNOWN_VENDOR("database.unknownVendor"),
    INVALID_PORT("database.invalidPort"),
    PASSWORD_FILE_UNREADABLE("database.passwordFileUnreadable"),
    SERVER_UNREACHABLE("database.serverUnreachable"),
    SIGN_IN_REFUSED("database.signInRefused"),
    DATABASE_MISSING("database.databaseMissing"),
    CONNECTION_FAILED("database.connectionFailed"),
}

/** Ends the start: the database is not usable. The message is the German text of [problem], never with a password. */
class DatabaseStartException(val problem: DatabaseProblem, val arguments: List<String>, cause: Throwable? = null) :
    RuntimeException(PersistenceMessages.format(problem.key, arguments), cause)

/** The texts of the persistence adapter (German for now), from the resource bundle i18n/persistence. */
object PersistenceMessages {
    const val BUNDLE = "i18n.persistence"

    fun format(key: String, arguments: List<String>, locale: Locale = Locale.GERMAN): String =
        MessageFormat(ResourceBundle.getBundle(BUNDLE, locale).getString(key), locale).format(arguments.toTypedArray())
}
