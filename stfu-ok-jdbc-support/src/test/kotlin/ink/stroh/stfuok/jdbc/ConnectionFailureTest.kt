package ink.stroh.stfuok.jdbc

import com.zaxxer.hikari.pool.HikariPool
import java.sql.SQLException
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q76: the kind of problem behind a failed PostgreSQL connection, from the SQL state the driver reports. */
class ConnectionFailureTest {

    private fun wrapped(sqlState: String?) = HikariPool.PoolInitializationException(SQLException("driver text", sqlState))

    @Test
    fun theSqlStateTellsTheKindOfProblem() {
        val states = listOf("08001", "08006", "28P01", "28000", "08004", "3D000", "53300", null)

        assertEquals(
            listOf(
                ConnectionProblem.SERVER_UNREACHABLE, ConnectionProblem.SERVER_UNREACHABLE,
                ConnectionProblem.SIGN_IN_REFUSED, ConnectionProblem.SIGN_IN_REFUSED, ConnectionProblem.SIGN_IN_REFUSED,
                ConnectionProblem.DATABASE_MISSING, ConnectionProblem.CONNECTION_FAILED, ConnectionProblem.CONNECTION_FAILED,
            ),
            states.map { ConnectionFailure.problem(wrapped(it)) },
        )
    }
}
