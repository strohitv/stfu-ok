package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.AccessKeyJson
import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

/** PS5 P7: POST /api/v1/access-key creates a new key; the old one stops working at once. */
@RestController
class AccessKeyController(private val accessKey: AccessKey) {
    @PostMapping("${Api.BASE}/access-key")
    fun renew() = AccessKeyJson(accessKey.renew())
}
