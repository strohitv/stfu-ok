package ink.stroh.stfuok.playlistservice.app

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/** STFU-OK Playlistservice (DEC Q298, Q302): the headless service, the same program on every machine. */
@SpringBootApplication
class PlaylistServiceApplication

fun main(args: Array<String>) {
    runApplication<PlaylistServiceApplication>(*args)
}
