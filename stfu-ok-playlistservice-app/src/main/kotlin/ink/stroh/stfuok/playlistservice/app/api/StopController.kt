package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.app.start.ServiceStop
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

/** PS7c item 18 (DEC Q315 a): POST /api/v1/stop (with the key) answers 202 and ends the service gracefully. */
@RestController
class StopController(private val stop: ServiceStop) {
    @PostMapping("${Api.BASE}/stop")
    fun stop(): ResponseEntity<Void> {
        stop.stop()
        return ResponseEntity.accepted().build()
    }
}
