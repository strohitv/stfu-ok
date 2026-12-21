package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.testkit.TokenStoreContract
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** PS3 P9, DEC Q291: the owner-only token file in the instance folder. */
class TokenFileStoreTest : TokenStoreContract() {

    @TempDir
    lateinit var folder: Path

    private val file by lazy { folder.resolve("tokens.properties") }
    private val clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC)
    private val log = RecordingLogger()

    override fun createStore(): TokenStore = TokenFileStore(file, clock, log)
}
