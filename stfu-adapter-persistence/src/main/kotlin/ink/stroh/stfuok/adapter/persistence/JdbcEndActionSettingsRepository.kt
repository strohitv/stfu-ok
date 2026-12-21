package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository

/** [EndActionSettingsRepository] on the app_setting table, keys "endAction.*" (DEC Q77, I2). */
class JdbcEndActionSettingsRepository(
    database: Database,
    private val log: System.Logger = System.getLogger(JdbcEndActionSettingsRepository::class.java.name),
) : EndActionSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): EndActionSettings {
        val values = SettingValues(PREFIX, settings.read(PREFIX), log)
        val defaults = EndActionSettings()
        return EndActionSettings(
            commandLine = values.text("commandLine", defaults.commandLine),
            closeAppWhenCommandStarts = values.boolean("closeAppWhenCommandStarts", defaults.closeAppWhenCommandStarts),
            scriptPath = values.text("scriptPath", defaults.scriptPath),
            closeAppWhenScriptStarts = values.boolean("closeAppWhenScriptStarts", defaults.closeAppWhenScriptStarts),
        )
    }

    override fun save(settings: EndActionSettings) = this.settings.write(
        PREFIX,
        mapOf(
            "commandLine" to settings.commandLine,
            "closeAppWhenCommandStarts" to settings.closeAppWhenCommandStarts.toString(),
            "scriptPath" to settings.scriptPath,
            "closeAppWhenScriptStarts" to settings.closeAppWhenScriptStarts.toString(),
        ),
    )

    private companion object {
        const val PREFIX = "endAction"
    }
}
