package ink.stroh.stfuok.adapter.persistence

import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11, DEC Q74-Q76: the pool for the user's PostgreSQL server. */
class PostgresDataSourceTest {

    @Test
    fun thePoolConnectsToTheConfiguredServerWithTenConnections() {
        val config = PostgresDataSource.config(PostgresSettings("db.local", 5433, "uploads", "marco", null), "secret")

        assertEquals(
            listOf("jdbc:postgresql://db.local:5433/uploads", "marco", "secret", 10),
            listOf(config.jdbcUrl, config.username, config.password, config.maximumPoolSize),
        )
    }
}
