package ink.stroh.stfuok.playlistservice.testapp

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** A controller that fails unexpectedly, for test 24. */
@RestController
class FailingController {
    @GetMapping("/api/v1/boom")
    fun boom(): String = error("geheimer Zustand")
}
