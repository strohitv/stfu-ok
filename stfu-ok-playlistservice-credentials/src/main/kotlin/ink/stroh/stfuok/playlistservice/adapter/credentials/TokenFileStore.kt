package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.util.Properties

/**
 * PS3 P9, DEC Q291: the YouTube credentials in [file] ("tokens.properties" in the instance folder), one entry
 * "channel.<id>" per channel. Not encrypted: only file permissions protect it (README). Written atomically.
 */
class TokenFileStore(private val file: Path, private val clock: Clock, private val log: System.Logger) : TokenStore {

    private val tokens: MutableMap<Long, String> = read()

    @Synchronized
    override fun save(channel: ChannelId, credential: String) {
        write(tokens + (channel.value to credential))
        tokens[channel.value] = credential
    }

    @Synchronized
    override fun load(channel: ChannelId): String? = tokens[channel.value]

    @Synchronized
    override fun delete(channel: ChannelId) {
        if (channel.value !in tokens) return
        write(tokens - channel.value)
        tokens.remove(channel.value)
    }

    private fun read(): MutableMap<Long, String> {
        if (!Files.exists(file)) return mutableMapOf()
        val properties = Properties().apply { Files.newBufferedReader(file).use(::load) }
        return properties.stringPropertyNames().associate { it.removePrefix(PREFIX).toLong() to properties.getProperty(it) }.toMutableMap()
    }

    /** A temporary file in the same folder replaces the old file in one move; memory changes only after. */
    private fun write(tokens: Map<Long, String>) {
        val folder = file.toAbsolutePath().parent
        Files.createDirectories(folder)
        val temporary = Files.createTempFile(folder, file.fileName.toString(), ".tmp")
        try {
            val properties = Properties().apply { tokens.forEach { (id, credential) -> setProperty("$PREFIX$id", credential) } }
            Files.newBufferedWriter(temporary).use { properties.store(it, null) }
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    companion object {
        const val FILE_NAME = "tokens.properties"
        private const val PREFIX = "channel."
    }
}
