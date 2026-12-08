package ink.stroh.stfuok

import ink.stroh.stfuok.startup.Launcher
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class StfuOkApplication

fun main(args: Array<String>) {
	Launcher.launch(args) { runApplication<StfuOkApplication>(*it) }
}
