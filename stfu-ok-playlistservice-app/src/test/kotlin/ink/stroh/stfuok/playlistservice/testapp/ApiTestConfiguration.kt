package ink.stroh.stfuok.playlistservice.testapp

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.api.SignInJson
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import ink.stroh.stfuok.playlistservice.app.api.ServiceVersion
import ink.stroh.stfuok.playlistservice.app.settings.LogLevel
import ink.stroh.stfuok.playlistservice.app.settings.RuntimeSettings
import ink.stroh.stfuok.playlistservice.app.settings.SettingsFileWriter
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.core.env.StandardEnvironment
import java.nio.file.Files
import org.springframework.context.annotation.Bean

/** What the API slices need besides the controllers; outside the app's packages, so the real app never scans it. */
@TestConfiguration(proxyBeanMethods = false)
class ApiTestConfiguration {
    @Bean
    fun serviceVersion() = ServiceVersion("9.9.9-test")

    @Bean
    fun signIn() = SignInJson("client-id-test.apps.googleusercontent.com", Api.YOUTUBE_SCOPE)

    /** A key in a fresh folder; tests read it with [keyOf]. */
    @Bean
    fun accessKey(): AccessKey = AccessKey.open(Files.createTempDirectory("ps5-api"))

    /** Log levels the settings applied, in order. */
    @Bean
    fun appliedLogLevels() = AppliedLogLevels()

    @Bean
    fun runtimeSettings(applied: AppliedLogLevels): RuntimeSettings {
        val folder = Files.createTempDirectory("ps5-settings")
        val environment = StandardEnvironment().apply {
            propertySources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)
            propertySources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME)
        }
        return RuntimeSettings(environment, SettingsFileWriter(folder)) { applied.levels += it }
    }

    /** PS7c item 18: stops the slices asked for. */
    @Bean
    fun recordedStops() = RecordedStops()

    @Bean
    fun serviceStop(stops: RecordedStops) = ink.stroh.stfuok.playlistservice.app.start.ServiceStop { stops.count++ }

    class RecordedStops {
        var count = 0
    }

    class AppliedLogLevels {
        val levels = mutableListOf<LogLevel>()
    }

    companion object {
        /** The key text of [accessKey] (only tests read the file). */
        fun keyOf(accessKey: AccessKey): String = Files.readString(accessKey.file).trim()
    }
}
