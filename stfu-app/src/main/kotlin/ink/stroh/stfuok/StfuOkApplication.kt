package ink.stroh.stfuok

import ink.stroh.stfuok.startup.InstanceFolder
import ink.stroh.stfuok.startup.Launcher
import ink.stroh.stfuok.instance.ShowRequests
import ink.stroh.stfuok.instance.SingleInstance
import org.springframework.boot.autoconfigure.AutoConfigurationExcludeFilter
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.TypeExcludeFilter
import org.springframework.boot.runApplication
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType

/**
 * PS5 P2: the scan leaves out the playlist service, which is its own program with its own Spring Boot app in
 * ink.stroh.stfuok.playlistservice (DEC Q302).
 */
@SpringBootApplication
@ComponentScan(
	excludeFilters = [
		// Spring Boot's own two filters, which this scan replaces.
		ComponentScan.Filter(type = FilterType.CUSTOM, classes = [TypeExcludeFilter::class]),
		ComponentScan.Filter(type = FilterType.CUSTOM, classes = [AutoConfigurationExcludeFilter::class]),
		ComponentScan.Filter(type = FilterType.REGEX, pattern = ["ink\\.stroh\\.stfuok\\.playlistservice\\..*"]),
	],
)
class StfuOkApplication

fun main(args: Array<String>) {
	Launcher.launch(args, instance = { claimInstance(args) }) { runApplication<StfuOkApplication>(*it) }
}

/** DEC Q229, X2: one running app per data folder; a second start shows the first one's window. */
private fun claimInstance(args: Array<String>): AutoCloseable? {
	val folder = InstanceFolder.of(args, System.getProperties(), System.getenv(), System.getProperty("os.name"), System.getProperty("user.home"))
	return SingleInstance(folder).claim { ShowRequests.PROCESS.show() }?.also { ShowRequests.held = it }
}
