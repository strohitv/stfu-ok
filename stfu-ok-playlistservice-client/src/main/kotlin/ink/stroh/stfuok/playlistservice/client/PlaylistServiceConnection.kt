package ink.stroh.stfuok.playlistservice.client

/**
 * PS6 P3: where the service is, its access key (DEC Q278) and the certificate fingerprint the user accepted on first
 * use (DEC Q277), or null. The caller stores all three; the key never appears in [toString].
 */
data class PlaylistServiceConnection(val address: String, val accessKey: String, val trustedFingerprint: String? = null) {
    override fun toString() = "PlaylistServiceConnection(address=$address, trustedFingerprint=$trustedFingerprint)"
}
