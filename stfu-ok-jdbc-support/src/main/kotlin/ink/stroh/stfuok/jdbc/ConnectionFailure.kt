package ink.stroh.stfuok.jdbc

import java.sql.SQLException

/** DEC Q76: the kinds of problem behind a failed PostgreSQL connection; each program words them itself. */
enum class ConnectionProblem { SERVER_UNREACHABLE, SIGN_IN_REFUSED, DATABASE_MISSING, CONNECTION_FAILED }

/** DEC Q76: the kind of problem behind a failed PostgreSQL connection, from the first SQL state in the causes. */
object ConnectionFailure {
    private val UNREACHABLE = setOf("08001", "08006")
    private val SIGN_IN_REFUSED = setOf("28P01", "28000", "08004")
    private const val DATABASE_MISSING = "3D000"

    fun problem(failure: Throwable): ConnectionProblem {
        val state = generateSequence(failure) { it.cause }.filterIsInstance<SQLException>().firstNotNullOfOrNull { it.sqlState }
        return when (state) {
            in UNREACHABLE -> ConnectionProblem.SERVER_UNREACHABLE
            in SIGN_IN_REFUSED -> ConnectionProblem.SIGN_IN_REFUSED
            DATABASE_MISSING -> ConnectionProblem.DATABASE_MISSING
            else -> ConnectionProblem.CONNECTION_FAILED
        }
    }

    /** The driver's own text: the message of the last SQL exception in the causes, else the failure's message. */
    fun detail(failure: Throwable): String =
        generateSequence(failure) { it.cause }.filterIsInstance<SQLException>().lastOrNull()?.message ?: failure.message.orEmpty()
}
