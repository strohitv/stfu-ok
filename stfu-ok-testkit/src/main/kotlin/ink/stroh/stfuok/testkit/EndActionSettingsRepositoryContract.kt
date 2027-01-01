package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [EndActionSettingsRepository] implementation must fulfil (DEC Q118, I2): the fake and the real adapters. */
abstract class EndActionSettingsRepositoryContract {

    protected abstract fun createRepository(): EndActionSettingsRepository

    @Test
    fun theDefaultsAreLoadedUntilSomethingIsSaved() {
        assertEquals(
            EndActionSettings(commandLine = "", closeAppWhenCommandStarts = false, scriptPath = "", closeAppWhenScriptStarts = false),
            createRepository().load(),
        )
    }

    @Test
    fun savedSettingsAreLoaded() {
        val repository = createRepository()
        val settings = EndActionSettings(
            commandLine = "rsync -a \"/videos/done\" backup:/videos && echo 'fertig' | mail -s Ende ich",
            closeAppWhenCommandStarts = true,
            scriptPath = "/home/me/Skripte/nach dem Upload.sh",
            closeAppWhenScriptStarts = true,
        )

        repository.save(settings)

        assertEquals(settings, repository.load())
    }
}
