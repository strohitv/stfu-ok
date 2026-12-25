package ink.stroh.stfuok.playlistservice.setup

import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import java.net.URI

/**
 * PS9 items 19-21 (DEC Q306 a): the control program and stfu-ok's window ask, when they show a service on this
 * computer, whether it should run as a service of this computer. Asked while the service is not set up and its
 * setting setup-question is still "ask"; [command] is null when the service JAR is not known (then nothing is asked).
 */
class ConnectedSetupQuestion(private val setup: ServiceSetup?, private val command: ServiceCommand?) {
    enum class Choice(val textKey: String) { USER("button.user"), SYSTEM("button.system"), NO("button.no"), NEVER("button.never") }

    fun due(client: PlaylistServiceClient): Boolean {
        val system = setup ?: return false
        if (command == null || system.state().kind != SetupKind.NONE) return false
        val settings = (client.settings() as? ClientResult.Success)?.value ?: return false
        return settings.setupQuestion.equals("ask", ignoreCase = true)
    }

    /**
     * USER and SYSTEM (PS9 item 35) stop the service started by hand (its lock must be free for the manager's start) and sets it up;
     * NEVER stores setup-question=never in the service's settings, so no place asks again.
     */
    fun answer(choice: Choice, client: PlaylistServiceClient): Result<Unit> = when (choice) {
        Choice.USER -> {
            client.stop()
            checkNotNull(setup).setUpUser(checkNotNull(command))
        }
        Choice.SYSTEM -> {
            client.stop()
            checkNotNull(setup).setUpSystem(checkNotNull(command))
        }
        Choice.NO -> Result.success(Unit)
        Choice.NEVER -> when (val changed = client.changeSettings(SettingsChangeJson(setupQuestion = "NEVER"))) {
            is ClientResult.Success -> Result.success(Unit)
            is ClientResult.Failure -> Result.failure(SetupException(changed.error.toString()))
        }
    }

    companion object {
        private val LOCAL = setOf("localhost", "127.0.0.1", "::1", "[::1]")

        /** Whether [address] (as the user entered it, PS6) names this computer. */
        fun isThisComputer(address: String): Boolean {
            val host = runCatching { URI(if ("://" in address) address else "https://$address").host }.getOrNull() ?: return false
            return host.lowercase() in LOCAL
        }
    }
}
