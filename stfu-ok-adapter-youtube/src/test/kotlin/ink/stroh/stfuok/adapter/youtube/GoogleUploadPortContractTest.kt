package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import com.google.api.client.util.NanoClock
import com.google.api.client.util.Sleeper
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.UploadPortContract
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.assertTrue

/** The YouTube adapter keeps the upload port contract, on the mock transport and with waits that do not wait. */
class GoogleUploadPortContractTest : UploadPortContract() {

    @TempDir
    lateinit var directory: Path

    private val google = FakeGoogle(SignedInChannel("UC-contract", "Contract channel", "DE"), "contract@example.com").also { it.videoId = videoId }
    private val credentials = InMemoryCredentialStore().also { store ->
        CredentialDataStore.forChannels(store).set(
            "UC-contract",
            StoredCredential().setAccessToken("access-1").setRefreshToken("refresh-1").setExpirationTimeMilliseconds(Long.MAX_VALUE / 2),
        )
    }
    private val authorization = GoogleAuthorization(
        { ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1")) },
        credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60)),
    )
    private val nanos = AtomicLong()

    /** The step started last; it runs when YouTube takes it. */
    private var task: Runnable? = null

    override fun createPort(): UploadPort = GoogleUploadPort(
        authorization, callbacks = Runnable::run, chunkSize = 256 * 1024,
        clock = NanoClock { nanos.get() }, sleeper = Sleeper { millis -> nanos.addAndGet(millis * 1_000_000) },
        runInBackground = { task = it },
    )

    override fun videoFile(): String = Files.write(directory.resolve("contract.mp4"), ByteArray(size) { it.toByte() }).toString()

    override fun youTubeTakesTheUpload(whileRunning: () -> Unit) {
        var first = true
        google.onChunk = { if (first) { first = false; whileRunning() } }
        val thread = Thread.ofPlatform().start(task!!)
        thread.join(10_000)
        assertTrue(!thread.isAlive, "the upload did not end within 10 s")
    }
}
