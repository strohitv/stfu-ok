package ink.stroh.stfuok.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class SqliteAutoUploaderSettingsRepositoryTest : JdbcAutoUploaderSettingsRepositoryContract() {
    @TempDir
    lateinit var directory: Path

    override val vendor by lazy { SqliteVendor(directory) }
}
