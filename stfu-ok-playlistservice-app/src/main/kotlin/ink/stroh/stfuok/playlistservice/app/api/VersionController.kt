package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.VersionJson
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** The build's version, the same as stfu-ok's (DEC Q295). */
data class ServiceVersion(val version: String)

/** PS5 P11: GET /api/v1/version, the one call without the access key (P7). */
@RestController
class VersionController(private val version: ServiceVersion) {
    @GetMapping("${Api.BASE}/version")
    fun version() = VersionJson(version.version, Api.VERSION)
}
