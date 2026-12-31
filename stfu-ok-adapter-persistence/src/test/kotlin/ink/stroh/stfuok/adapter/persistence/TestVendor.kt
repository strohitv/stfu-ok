package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path

/** The database a JDBC contract runs on (spec/11 "tests"): a SQLite file in unit tests, PostgreSQL in ITs. */
interface TestVendor {
    /** An empty database, migrated to the latest schema. */
    fun migrated(): HikariDataSource

    /** A migrated database with the accounts and the template the contracts refer to. */
    fun seeded(): HikariDataSource = migrated().also(TestDatabase::seed)

    /** From now on every insert into [table] fails, like a full disk would. */
    fun refuseInserts(jdbc: JdbcClient, table: String)

    /** The type [storedType] reports for a whole number. */
    val integerType: String

    /** The type the database reports for the value in [column] of the single row of [table]. */
    fun storedType(jdbc: JdbcClient, table: String, column: String): String
}

class SqliteVendor(private val directory: Path) : TestVendor {
    override fun migrated(): HikariDataSource = TestDatabase.migrated(directory)

    override fun refuseInserts(jdbc: JdbcClient, table: String) {
        jdbc.sql("CREATE TRIGGER refuse_$table BEFORE INSERT ON $table BEGIN SELECT RAISE(ABORT, 'disk full'); END").update()
    }

    override val integerType = "integer"

    override fun storedType(jdbc: JdbcClient, table: String, column: String): String =
        jdbc.sql("SELECT typeof($column) FROM $table").query(String::class.java).single()
}
