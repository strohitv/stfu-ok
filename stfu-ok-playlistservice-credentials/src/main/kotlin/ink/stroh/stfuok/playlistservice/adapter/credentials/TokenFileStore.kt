package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Properties

/**
 * PS3 P9, DEC Q291: the YouTube credentials in [file] ("tokens.properties" in the instance folder), one entry
 * "channel.<id>" per channel. Not encrypted: only file permissions protect it (README): it is owner-only, and a file
 * others could read is narrowed at start with a warning. Written atomically. A file that cannot be read is set aside
 * (like DEC Q90) and the store starts empty; no message ever holds a credential.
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
        if (OwnerOnlyFiles.restrict(file)) {
            log.log(System.Logger.Level.WARNING, "The token file {0} could be read by other users; now only its owner can read it", file)
        }
        return try {
            parse(Properties().apply { Files.newBufferedReader(file).use(::load) })
        } catch (unreadable: UnreadableTokenFile) {
            setAside(unreadable.reason)
        } catch (unreadable: IOException) {
            setAside(unreadable.javaClass.simpleName)
        } catch (malformed: IllegalArgumentException) {
            setAside(malformed.message.orEmpty())
        }
    }

    private fun parse(properties: Properties): MutableMap<Long, String> =
        properties.stringPropertyNames().associate { key ->
            val id = key.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.toLongOrNull() ?: throw UnreadableTokenFile("unknown entry '$key'")
            id to properties.getProperty(key)
        }.toMutableMap()

    private fun setAside(reason: String): MutableMap<Long, String> {
        val aside = file.resolveSibling("${file.fileName}.unreadable-${STAMP.format(clock.instant())}")
        Files.move(file, aside)
        log.log(
            System.Logger.Level.WARNING,
            "The token file {0} cannot be read ({1}); it was renamed to {2} and its channels need a new sign-in",
            file,
            reason,
            aside,
        )
        return mutableMapOf()
    }

    /** [reason] names what is wrong, never a value. */
    private class UnreadableTokenFile(val reason: String) : Exception(reason)

    /** A temporary file in the same folder replaces the old file in one move; memory changes only after. */
    private fun write(tokens: Map<Long, String>) {
        val folder = file.toAbsolutePath().parent
        Files.createDirectories(folder)
        val temporary = OwnerOnlyFiles.createTemporary(folder, file.fileName.toString())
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
        private val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    }
}
