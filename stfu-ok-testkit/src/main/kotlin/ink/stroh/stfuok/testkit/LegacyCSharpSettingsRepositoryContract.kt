package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.LegacyCSharpSettings
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [LegacyCSharpSettingsRepository] implementation must fulfil (CS3 P4). */
abstract class LegacyCSharpSettingsRepositoryContract {

    protected abstract fun createRepository(): LegacyCSharpSettingsRepository

    @Test
    fun theFolderIsBlankUntilSomethingIsSaved() {
        assertEquals(LegacyCSharpSettings(folder = ""), createRepository().load())
    }

    @Test
    fun aSavedFolderIsLoadedAndASecondSaveOverwritesIt() {
        val repository = createRepository()

        repository.save(LegacyCSharpSettings("""C:\Tools\stfu"""))
        val first = repository.load()
        repository.save(LegacyCSharpSettings("D:\\stfu alt"))

        assertEquals(LegacyCSharpSettings("""C:\Tools\stfu"""), first)
        assertEquals(LegacyCSharpSettings("D:\\stfu alt"), repository.load())
    }
}
