package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.instance.ShowRequests
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/** "STFU-OK Playlistservice", the control program (DEC Q302, PS7c): Spring Boot without web. */
@SpringBootApplication
class ControlApplication

fun main(args: Array<String>) {
    ShowRequests.held = ControlLauncher.launch(args, onShow = { ShowRequests.PROCESS.show() }) { runApplication<ControlApplication>(*it) }
}
