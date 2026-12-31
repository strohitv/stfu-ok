package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.ConnectionProblem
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
    ;

    companion object {
        /** The text of a failed connection's kind of problem (DEC Q76). */
        fun of(problem: ConnectionProblem): DatabaseProblem = when (problem) {
            ConnectionProblem.SERVER_UNREACHABLE -> SERVER_UNREACHABLE
            ConnectionProblem.SIGN_IN_REFUSED -> SIGN_IN_REFUSED
            ConnectionProblem.DATABASE_MISSING -> DATABASE_MISSING
            ConnectionProblem.CONNECTION_FAILED -> CONNECTION_FAILED
        }
    }
}

/** Ends the start: the database is not usable. The message is the German text of [problem], never with a password. */
class DatabaseStartException(val problem: DatabaseProblem, val arguments: List<String>, cause: Throwable? = null) :
    RuntimeException(PersistenceMessages.format(problem.key, arguments), cause)

/** The texts of the persistence adapter (German for now), from the resource bundle i18n/persistence. */
object PersistenceMessages {
    const val BUNDLE = "i18n.persistence"

    /** German is the base file: no detour through the JVM's default language (DEC X3). */
    private val NO_FALLBACK = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)

    fun format(key: String, arguments: List<String>, locale: Locale = Locale.GERMAN): String =
        MessageFormat(ResourceBundle.getBundle(BUNDLE, locale, NO_FALLBACK).getString(key), locale).format(arguments.toTypedArray())
}
