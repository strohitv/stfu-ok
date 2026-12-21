package ink.stroh.stfuok.playlistservice.core.domain

/**
 * Removes the shapes of Google tokens from a text before it is stored or shown (PS2 test 31): Bearer headers,
 * access tokens ("ya29."), refresh tokens ("1//") and token, secret and verifier parameters. The YouTube adapter
 * must not put them into texts in the first place; this is the second line.
 */
object SecretText {

    private const val REDACTED = "[redacted]"
    private val patterns = listOf(
        Regex("(?i)(bearer\\s+)\\S+") to "$1$REDACTED",
        Regex("(?i)((?:access_token|refresh_token|id_token|client_secret|code_verifier)[\"']?\\s*[=:]\\s*[\"']?)[^&\\s\"',}]+") to "$1$REDACTED",
        Regex("ya29\\.[\\w.-]+") to REDACTED,
        Regex("1//[\\w.-]+") to REDACTED,
    )

    fun redact(text: String): String = patterns.fold(text) { result, (pattern, replacement) -> pattern.replace(result, replacement) }
}
