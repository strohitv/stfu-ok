package ink.stroh.stfuok.playlistservice.app.api

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** The build's version, the same as stfu-ok's (DEC Q295). */
data class ServiceVersion(val version: String)

/** The answer of GET /api/v1/version; [apiVersion] rises only with a change clients must know about. */
data class VersionJson(val version: String, val apiVersion: Int)

/** PS5 P11: GET /api/v1/version, the one call without the access key (P7). */
@RestController
class VersionController(private val version: ServiceVersion) {
    @GetMapping("${Api.BASE}/version")
    fun version() = VersionJson(version.version, Api.VERSION)
}

/** The versioned API (DEC Q275). */
object Api {
    const val BASE = "/api/v1"
    const val VERSION = 1
}
