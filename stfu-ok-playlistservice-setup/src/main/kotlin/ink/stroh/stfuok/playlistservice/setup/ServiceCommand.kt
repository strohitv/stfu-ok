package ink.stroh.stfuok.playlistservice.setup

/**
 * PS9 P2 (DEC Q326, Q329): how a service manager starts the service: the Java and the JAR it runs from now, its
 * instance folder, and the flag that tells the service a manager started it (so it never asks the setup question).
 */
data class ServiceCommand(val java: String, val jar: String, val folder: String) {
    val arguments: List<String> get() = listOf(java, "-jar", jar, "--stfuok.playlistservice.folder=$folder", MANAGED)

    companion object {
        const val MANAGED = "--stfuok.playlistservice.managed"
    }
}
