package ink.stroh.stfuok

import ink.stroh.stfuok.startup.InstanceFolder
import ink.stroh.stfuok.startup.Launcher
import ink.stroh.stfuok.startup.ShowRequests
import ink.stroh.stfuok.startup.SingleInstance
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class StfuOkApplication

fun main(args: Array<String>) {
	Launcher.launch(args, instance = { claimInstance(args) }) { runApplication<StfuOkApplication>(*it) }
}

/** DEC Q229, X2: one running app per data folder; a second start shows the first one's window. */
private fun claimInstance(args: Array<String>): AutoCloseable? {
	val folder = InstanceFolder.of(args, System.getProperties(), System.getenv(), System.getProperty("os.name"), System.getProperty("user.home"))
	return SingleInstance(folder).claim { ShowRequests.PROCESS.show() }?.also { ShowRequests.held = it }
}
