package ink.stroh.stfuok.mock

import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.instance.ShowRequests
import ink.stroh.stfuok.instance.SingleInstance
import ink.stroh.stfuok.startup.InstanceFolder
import ink.stroh.stfuok.startup.Launcher
import ink.stroh.stfuok.wiring.CredentialConfiguration
import ink.stroh.stfuok.wiring.GoogleConfiguration
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.TypeExcludeFilter
import org.springframework.boot.autoconfigure.AutoConfigurationExcludeFilter
import org.springframework.boot.runApplication
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType

/**
 * CS7a1 P3 (DEC Q389 a): stfu-ok with fakes instead of Google. It scans stfu-ok as stfu-ok-app does, but without the
 * Google adapter's wiring and the OS secure storage, which [MockGoogleConfiguration] replaces, and without stfu-ok-app's
 * own application class (whose scan would bring them back). Never part of a release.
 */
@SpringBootApplication
@ComponentScan(
    basePackages = ["ink.stroh.stfuok"],
    excludeFilters = [
        ComponentScan.Filter(type = FilterType.CUSTOM, classes = [TypeExcludeFilter::class]),
        ComponentScan.Filter(type = FilterType.CUSTOM, classes = [AutoConfigurationExcludeFilter::class]),
        ComponentScan.Filter(type = FilterType.REGEX, pattern = ["ink\\.stroh\\.stfuok\\.playlistservice\\..*"]),
        ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = [StfuOkApplication::class, GoogleConfiguration::class, CredentialConfiguration::class],
        ),
    ],
)
class StfuOkMockApplication

fun main(args: Array<String>) {
    // P9: its own database and log, before the instance lock and Spring read them.
    MockData.prepare(args, System.getProperties(), System.getenv(), System.getProperty("os.name"), System.getProperty("user.home"))
    Launcher.launch(args, instance = { claimInstance(args) }) { runApplication<StfuOkMockApplication>(*it) }
}

/** As stfu-ok (DEC Q229, X2): one running mock per data folder; a second start shows the first one's window. */
private fun claimInstance(args: Array<String>): AutoCloseable? {
    val folder = InstanceFolder.of(args, System.getProperties(), System.getenv(), System.getProperty("os.name"), System.getProperty("user.home"))
    return SingleInstance(folder).claim { ShowRequests.PROCESS.show() }?.also { ShowRequests.held = it }
}
