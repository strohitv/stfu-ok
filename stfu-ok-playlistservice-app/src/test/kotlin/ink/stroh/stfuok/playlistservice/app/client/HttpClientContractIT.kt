package ink.stroh.stfuok.playlistservice.app.client

import ink.stroh.stfuok.playlistservice.app.PlaylistService
import ink.stroh.stfuok.playlistservice.app.tls.Pem
import ink.stroh.stfuok.playlistservice.client.HttpPlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.testapp.FullAppTestConfiguration
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
import ink.stroh.stfuok.playlistservice.testkit.PlaylistServiceClientContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import org.springframework.context.ConfigurableApplicationContext
import java.net.ServerSocket
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager

/** PS6 item 26: the client contract on HttpPlaylistServiceClient against the whole service (SQLite, FakeYouTube, HTTPS). */
class HttpClientContractIT : PlaylistServiceClientContract() {
    @TempDir
    lateinit var folder: Path

    private lateinit var context: ConfigurableApplicationContext
    private val port = ServerSocket(0).use { it.localPort }

    @BeforeEach
    fun start() {
        context = PlaylistService.application(FullAppTestConfiguration::class.java).run(
            "--stfuok.playlistservice.folder=$folder",
            "--stfuok.playlistservice.server.port=$port",
            "--STFUOK_GOOGLE_CLIENT_ID=id-it",
            "--STFUOK_GOOGLE_CLIENT_SECRET=secret-it",
        )
    }

    @AfterEach
    fun stop() = context.close()

    override val serviceClientId = "id-it"

    override val youTube: FakeYouTube get() = context.getBean(FakeYouTube::class.java)

    override fun accessKey(): String = Files.readString(folder.resolve("access-key")).trim()

    override fun client() = clientWithKey(accessKey())

    override fun clientWithKey(key: String) = HttpPlaylistServiceClient(
        PlaylistServiceConnection("127.0.0.1:$port", key, fingerprint()),
        systemTrust = nothingTrusted(),
    )

    /** The fingerprint the user accepted on first use (P5). */
    private fun fingerprint(): String =
        Pem.read(folder.resolve("tls").resolve("self-signed-certificate.pem"), folder.resolve("tls").resolve("self-signed-key.pem")).fingerprint

    /** A system trust without any certificate, so only the fingerprint counts. */
    private fun nothingTrusted(): X509ExtendedTrustManager {
        val empty = KeyStore.getInstance("PKCS12").apply { load(null, null) }
        return TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(empty) }
            .trustManagers.filterIsInstance<X509ExtendedTrustManager>().single()
    }
}
