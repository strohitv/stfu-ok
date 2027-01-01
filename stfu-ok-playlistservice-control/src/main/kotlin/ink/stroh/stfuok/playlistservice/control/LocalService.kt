package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.setup.ServiceCommand
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Properties

/**
 * DEC Q314 (c): the playlist service on this computer, read from its instance folder (PS3, PS5): the folder the
 * settings name, else "stfu-ok-playlistservice" in the application data, the same as the service's default.
 */
object LocalService {
    const val FOLDER_NAME = "stfu-ok-playlistservice"
    const val SETTINGS_FILE = "playlistservice.properties"
    const val PORT_KEY = "stfuok.playlistservice.server.port"
    const val DEFAULT_PORT = 45892
    const val ACCESS_KEY_FILE = "access-key"
    const val SELF_SIGNED_CERTIFICATE = "tls/self-signed-certificate.pem"
    const val CERTIFICATE_KEY = "stfuok.playlistservice.tls.certificate"
    const val KEYSTORE_KEY = "stfuok.playlistservice.tls.keystore"

    /** What the instance folder tells; the key is never in [toString]. */
    sealed interface Reading {
        data class Found(val connection: PlaylistServiceConnection) : Reading

        /** No instance folder, or the service never started there (no access-key file). */
        data object Missing : Reading

        /** The folder is there but cannot be read; [reason] names the file, never the key. */
        data class Unreadable(val reason: String) : Reading
    }

    /** PS9 items 19 and 34: what the service manager runs: this Java, the service JAR as for "Starten", the folder. */
    fun setupCommand(settings: ControlSettings, osName: String, env: Map<String, String> = System.getenv()): ServiceCommand? {
        val jar = ServiceJar.find(settings.serviceJar, ServiceJar.own()) ?: return null
        val folder = folder(settings.serviceFolder, osName, System.getProperty("user.home"), env)
        val java = Path.of(System.getProperty("java.home"), "bin", if (osName.lowercase().startsWith("windows")) "javaw.exe" else "java")
        return ServiceCommand(java.toString(), jar.toString(), folder.toString())
    }

    fun folder(configured: Path?, osName: String, home: String, env: Map<String, String>): Path =
        configured ?: ApplicationDataDirectory.of(osName, home, env).resolve(FOLDER_NAME)

    /** The settings file of the service (DEC Q309), empty when there is none. */
    fun settings(folder: Path): Properties = Properties().apply {
        val file = folder.resolve(SETTINGS_FILE)
        if (Files.isRegularFile(file)) Files.newBufferedReader(file).use(::load)
    }

    /** The HTTPS port from the file; a port given only as start argument or environment variable is not seen (Q314). */
    fun port(folder: Path): Int = settings(folder).getProperty(PORT_KEY)?.trim()?.toIntOrNull() ?: DEFAULT_PORT

    /** The connection to the service in [folder]: localhost on its port, its access key and its certificate. */
    fun read(folder: Path): Reading {
        val keyFile = folder.resolve(ACCESS_KEY_FILE)
        if (!Files.exists(keyFile)) return Reading.Missing
        val key = reading(keyFile) { Files.readString(keyFile).trim() }.getOrElse { return Reading.Unreadable(it.message.orEmpty()) }
        val certificate = certificate(folder)
        val fingerprint = reading(certificate) { fingerprint(it) }.getOrElse { return Reading.Unreadable(it.message.orEmpty()) }
        return Reading.Found(PlaylistServiceConnection("localhost:${port(folder)}", key, fingerprint))
    }

    /** [read] of [file]; a failure carries the file's name and the reason, never the content. */
    private fun <T> reading(file: Path?, read: (Path?) -> T): Result<T> = try {
        Result.success(read(file))
    } catch (e: java.io.IOException) {
        Result.failure(java.io.IOException("$file: ${e.javaClass.simpleName} ${e.message}"))
    } catch (e: java.security.GeneralSecurityException) {
        Result.failure(java.io.IOException("$file: ${e.javaClass.simpleName} ${e.message}"))
    }

    /**
     * The certificate the service presents: a given PEM (a relative path counts from the folder), else the self-signed
     * one. A keystore needs its password, so its certificate is left to the system's trust (null fingerprint).
     */
    private fun certificate(folder: Path): Path? {
        val settings = settings(folder)
        if (!settings.getProperty(KEYSTORE_KEY).isNullOrBlank()) return null
        return settings.getProperty(CERTIFICATE_KEY)?.trim()?.takeIf { it.isNotEmpty() }?.let { folder.resolve(it) }
            ?: folder.resolve(SELF_SIGNED_CERTIFICATE)
    }

    /** SHA-256 of the first certificate in [pem] as hex pairs with ":", as the service logs it (PS5 P6). */
    private fun fingerprint(pem: Path?): String? {
        if (pem == null || !Files.isRegularFile(pem)) return null
        val certificate = Files.newInputStream(pem).use { CertificateFactory.getInstance("X.509").generateCertificates(it).first() as X509Certificate }
        return MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) }
    }
}
