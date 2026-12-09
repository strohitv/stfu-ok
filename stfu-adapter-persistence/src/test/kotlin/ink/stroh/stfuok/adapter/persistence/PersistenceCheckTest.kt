package ink.stroh.stfuok.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** spec/11 "persistence checks". */
class PersistenceCheckTest {

    @TempDir
    lateinit var directory: Path

    @Test
    fun aDatabaseInMemoryOrWithoutAFileIsRefused() {
        val missing = directory.resolve("missing.db")
        val messages = listOf("jdbc:sqlite::memory:", "jdbc:sqlite:file:stfu?mode=memory&cache=shared", "jdbc:sqlite:", "jdbc:sqlite:$missing")
            .map { assertFailsWith<IllegalStateException> { PersistenceCheck.verify(it) }.message }

        assertEquals(
            List(3) { "The database is not file-based; data would be lost at exit" } + "The database file $missing does not exist",
            messages,
        )
    }

    @Test
    fun anExistingFileIsAccepted() {
        val file = Files.createFile(directory.resolve("stfu.db"))

        assertEquals(file, PersistenceCheck.verify("jdbc:sqlite:$file"))
    }
}
