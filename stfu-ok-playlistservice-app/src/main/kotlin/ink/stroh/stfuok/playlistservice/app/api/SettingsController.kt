package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.app.settings.RuntimeSettings
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

/** The settings that change while running; "overridden": a start argument or environment variable wins at the next start. */
data class SettingsJson(val logLevel: String, val logLevelOverridden: Boolean, val setupQuestion: String, val setupQuestionOverridden: Boolean) {
    companion object {
        fun of(values: RuntimeSettings.Values) =
            SettingsJson(values.logLevel.name, values.logLevelOverridden, values.setupQuestion.name, values.setupQuestionOverridden)
    }
}

/** A change; a missing field stays as it is. */
data class SettingsChangeJson(val logLevel: String? = null, val setupQuestion: String? = null)

/** PS5 P5, DEC Q309: GET and PUT /api/v1/settings. */
@RestController
class SettingsController(private val settings: RuntimeSettings) {

    @GetMapping("${Api.BASE}/settings")
    fun current() = SettingsJson.of(settings.current())

    @PutMapping("${Api.BASE}/settings")
    fun change(@RequestBody change: SettingsChangeJson): SettingsJson {
        settings.change(change.logLevel, change.setupQuestion)
        return current()
    }
}
