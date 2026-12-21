package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class SqliteServiceRepositoryRulesTest : ServiceRepositoryRulesContract() {

    @TempDir
    lateinit var folder: Path

    override fun migratedDatabase(): HikariDataSource = ServiceTestDatabase.migrated(folder)
}
