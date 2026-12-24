package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

/** The new key, answered once to the caller who still had the old one (over TLS). */
data class AccessKeyJson(val accessKey: String) {
    override fun toString() = "AccessKeyJson"
}

/** PS5 P7: POST /api/v1/access-key creates a new key; the old one stops working at once. */
@RestController
class AccessKeyController(private val accessKey: AccessKey) {
    @PostMapping("${Api.BASE}/access-key")
    fun renew() = AccessKeyJson(accessKey.renew())
}
