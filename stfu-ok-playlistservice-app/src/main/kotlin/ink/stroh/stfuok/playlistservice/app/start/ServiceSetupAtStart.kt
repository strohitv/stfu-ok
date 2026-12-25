package ink.stroh.stfuok.playlistservice.app.start

import ink.stroh.stfuok.playlistservice.adapter.persistence.ServiceFolder
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettings
import ink.stroh.stfuok.playlistservice.app.settings.SettingsFileWriter
import ink.stroh.stfuok.playlistservice.setup.ServiceCommand
import ink.stroh.stfuok.playlistservice.setup.ServiceSetup
import ink.stroh.stfuok.playlistservice.setup.SetupQuestion
import ink.stroh.stfuok.playlistservice.setup.SetupTexts
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.Properties

/**
 * PS9 items 14-18 (DEC Q306): before the service starts (and takes its lock) it asks in the terminal whether it
 * should run as a service of this computer. The setting setup-question comes from a start argument, an environment
 * variable or the settings file, like every setting (DEC Q309); "nicht mehr fragen" is written into the file.
 */
object ServiceSetupAtStart {
    /** The real start: this process's terminal, folder, Java and JAR (checked by hand, README). */
    fun forThisStart(args: Array<String>): SetupQuestion.Outcome {
        val env = System.getenv()
        val console = System.console()
        val folder = ServiceFolder.of(
            { key -> args.firstOrNull { it.startsWith("--$key=") }?.substringAfter('=') ?: System.getProperty(key) ?: env[key.uppercase().replace('.', '_')] },
            System.getProperty("os.name"), System.getProperty("user.home"), env,
        )
        val jar = runningJar(System.getProperty("java.class.path").orEmpty()) {
            runCatching { Path.of(ServiceSetupAtStart::class.java.protectionDomain.codeSource.location.toURI()) }.getOrNull()
        }
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        return run(
            args.toList(), env, console?.isTerminal == true, folder, ServiceSetup.forThisComputer(), jar, java, Locale.getDefault(),
            { console?.readLine() },
        ) { text -> if (text.endsWith(" ")) print(text) else println(text); System.out.flush() }
    }

    /**
     * The JAR this process runs from: with java -jar the class path is that JAR; else the [codeSource] when it is a
     * JAR (inside a Spring Boot JAR the code source is a nested path without a file name).
     */
    fun runningJar(classPath: String, codeSource: () -> Path?): String? {
        val started = classPath.takeIf { it.endsWith(".jar") && File.pathSeparator !in it }?.let(Path::of)?.takeIf(Files::isRegularFile)
        return started?.toAbsolutePath()?.toString()
            ?: codeSource()?.takeIf { it.fileName?.toString()?.endsWith(".jar") == true }?.toString()
    }

    @Suppress("LongParameterList")
    fun run(
        args: List<String>,
        env: Map<String, String>,
        terminal: Boolean,
        folder: Path,
        setup: ServiceSetup?,
        jar: String?,
        java: String,
        locale: Locale,
        read: () -> String?,
        write: (String) -> Unit,
    ): SetupQuestion.Outcome {
        val system = setup ?: return SetupQuestion.Outcome.CONTINUE
        val runningJar = jar ?: return SetupQuestion.Outcome.CONTINUE
        if (!SetupQuestion.due(terminal, args, env, setting(args, env, folder), system.state())) return SetupQuestion.Outcome.CONTINUE
        val command = ServiceCommand(java, runningJar, folder.toAbsolutePath().toString())
        return SetupQuestion(SetupTexts.forSystem(locale), read, write, system, command) {
            SettingsFileWriter(folder).set(ServiceSettings.SETUP_QUESTION, "never")
        }.ask()
    }

    private fun setting(args: List<String>, env: Map<String, String>, folder: Path): String? {
        val key = ServiceSettings.SETUP_QUESTION
        args.firstOrNull { it.startsWith("--$key=") }?.let { return it.substringAfter('=') }
        env[key.uppercase().replace('.', '_').replace('-', '_')]?.let { return it }
        val file = folder.resolve("playlistservice.properties")
        if (!Files.isRegularFile(file)) return null
        return Properties().apply { Files.newBufferedReader(file).use(::load) }.getProperty(key)
    }
}
