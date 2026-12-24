package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.api.SettingsJson
import ink.stroh.stfuok.playlistservice.app.settings.RuntimeSettings
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

/** The wire form of the running settings. */
fun RuntimeSettings.Values.toJson() = SettingsJson(logLevel.name, logLevelOverridden, setupQuestion.name, setupQuestionOverridden)

/** PS5 P5, DEC Q309: GET and PUT /api/v1/settings. */
@RestController
class SettingsController(private val settings: RuntimeSettings) {

    @GetMapping("${Api.BASE}/settings")
    fun current() = settings.current().toJson()

    @PutMapping("${Api.BASE}/settings")
    fun change(@RequestBody change: SettingsChangeJson): SettingsJson {
        settings.change(change.logLevel, change.setupQuestion)
        return current()
    }
}
