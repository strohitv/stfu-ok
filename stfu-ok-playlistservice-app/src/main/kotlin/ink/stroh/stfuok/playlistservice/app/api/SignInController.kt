package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.SignInJson
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** PS7a P3: GET /api/v1/sign-in, the client id and scope for the sign-in from the desktop (DEC Q279). */
@RestController
class SignInController(private val signIn: SignInJson) {
    @GetMapping("${Api.BASE}/sign-in")
    fun signIn() = signIn
}
