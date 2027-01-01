package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "database selection", DEC Q73-Q76: with stfuok.database.vendor=postgresql the adapter runs on PostgreSQL. */
class PostgresPersistenceConfigurationIT {

    @TempDir
    lateinit var directory: Path

    private val server = PostgresTestDatabase.server

    private fun runner(databaseName: String): ApplicationContextRunner {
        val passwordFile = Files.writeString(directory.resolve("password"), server.password)
        return ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(FlywayAutoConfiguration::class.java))
            .withUserConfiguration(PersistenceConfiguration::class.java)
            .withBean(Clock::class.java, { Clock.systemUTC() })
            .withBean(CredentialStore::class.java, { InMemoryCredentialStore() })
            .withPropertyValues(
                "spring.flyway.locations=classpath:db/migration/{vendor}",
                "stfuok.database.file=${directory.resolve("stfu-ok.db")}",
                "stfuok.database.vendor=postgresql",
                "stfuok.database.postgresql.host=${server.host}",
                "stfuok.database.postgresql.port=${server.firstMappedPort}",
                "stfuok.database.postgresql.name=$databaseName",
                "stfuok.database.postgresql.user=${server.username}",
                "stfuok.database.postgresql.password-file=$passwordFile",
            )
    }

    @Test
    fun theRepositoriesStoreInTheMigratedPostgresqlDatabase() {
        val databaseName = PostgresTestDatabase.createDatabase()

        runner(databaseName).run { context ->
            context.getBean(AccountRepository::class.java).save(TestAccounts.A)
        }

        val stored = PostgresTestDatabase.dataSource(databaseName).use { dataSource ->
            JdbcClient.create(dataSource).sql("SELECT id FROM account").query(String::class.java).list()
        }
        assertEquals(listOf(TestAccounts.A.id.value), stored)
    }
}
