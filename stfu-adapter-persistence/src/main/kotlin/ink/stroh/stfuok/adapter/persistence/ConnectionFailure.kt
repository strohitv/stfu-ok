package ink.stroh.stfuok.adapter.persistence

import java.sql.SQLException

/** DEC Q76: the kind of problem behind a failed PostgreSQL connection, from the first SQL state in the causes. */
object ConnectionFailure {
    private val UNREACHABLE = setOf("08001", "08006")
    private val SIGN_IN_REFUSED = setOf("28P01", "28000", "08004")
    private const val DATABASE_MISSING = "3D000"

    fun problem(failure: Throwable): DatabaseProblem {
        val state = generateSequence(failure) { it.cause }.filterIsInstance<SQLException>().firstNotNullOfOrNull { it.sqlState }
        return when (state) {
            in UNREACHABLE -> DatabaseProblem.SERVER_UNREACHABLE
            in SIGN_IN_REFUSED -> DatabaseProblem.SIGN_IN_REFUSED
            DATABASE_MISSING -> DatabaseProblem.DATABASE_MISSING
            else -> DatabaseProblem.CONNECTION_FAILED
        }
    }
}
