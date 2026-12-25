package ink.stroh.stfuok.playlistservice.app

import ink.stroh.stfuok.playlistservice.app.start.ServiceEnvironmentPreparation
import ink.stroh.stfuok.playlistservice.app.start.ServiceLauncher
import ink.stroh.stfuok.playlistservice.app.start.ServiceSetupAtStart
import ink.stroh.stfuok.playlistservice.setup.SetupQuestion
import ink.stroh.stfuok.playlistservice.app.start.ServiceStartListener
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import kotlin.system.exitProcess

/** STFU-OK Playlistservice (DEC Q298, Q302): the headless service, the same program on every machine. */
@SpringBootApplication
class PlaylistServiceApplication

/** Builds the service application; tests add [sources] that replace parts of it. */
object PlaylistService {
    fun application(vararg sources: Class<*>): SpringApplication =
        SpringApplication(PlaylistServiceApplication::class.java, *sources).apply {
            setHeadless(true)
            addListeners(ServiceStartListener(ServiceEnvironmentPreparation(System.getProperty("os.name"), System.getProperty("user.home"), System.getenv())))
        }
}

/** Runs in the foreground until stopped (P1); a refused start ends with exit code 1 and one line (P8). */
fun main(args: Array<String>) {
    // PS9 (DEC Q306): asked before the start; a new user service runs the service from now on.
    if (ServiceSetupAtStart.forThisStart(args) == SetupQuestion.Outcome.EXIT) return
    val code = ServiceLauncher.launch(System.err) { PlaylistService.application().run(*args) }
    if (code != 0) exitProcess(code)
}
